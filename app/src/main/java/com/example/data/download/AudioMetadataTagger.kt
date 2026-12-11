package com.example.data.download

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.charset.Charset
import java.util.Locale

/**
 * Self-contained metadata & cover art embedder for downloaded M4A/MP4 and MP3 audio files.
 * - Crops & scales downloaded thumbnails into ~600x600 square JPEGs.
 * - Writes iTunes-style moov/udta/meta/ilst atoms (covr, ©nam, ©ART, ©alb) into M4A/MP4
 *   while updating stco/co64 (and fMP4 tfhd base_data_offset) so files remain playable.
 * - Writes ID3v2.3 frames (TIT2, TPE1, TALB, APIC) into MP3 files.
 */
object AudioMetadataTagger {

    private const val TAG = "AudioMetadataTagger"
    private const val MAX_MOOV_BYTES = 32 * 1024 * 1024L
    private const val MAX_MOOF_BYTES = 8 * 1024 * 1024L

    private val ATOM_CNAM = byteArrayOf(0xA9.toByte(), 'n'.code.toByte(), 'a'.code.toByte(), 'm'.code.toByte())
    private val ATOM_CART = byteArrayOf(0xA9.toByte(), 'A'.code.toByte(), 'R'.code.toByte(), 'T'.code.toByte())
    private val ATOM_CALB = byteArrayOf(0xA9.toByte(), 'a'.code.toByte(), 'l'.code.toByte(), 'b'.code.toByte())
    private val ATOM_COVR = "covr".toByteArray(Charsets.US_ASCII)

    private val MP4_CONTAINER_ATOMS = setOf("moov", "trak", "mdia", "minf", "stbl")

    fun prepareSquareJpegArtwork(imageBytes: ByteArray, targetSize: Int = 600): ByteArray? {
        if (imageBytes.isEmpty()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, bounds)
            val rawW = bounds.outWidth
            val rawH = bounds.outHeight
            if (rawW <= 0 || rawH <= 0) return@runCatching null

            var sampleSize = 1
            val minSideRaw = minOf(rawW, rawH)
            while (minSideRaw / (sampleSize * 2) >= targetSize) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, decodeOpts)
                ?: return@runCatching null

            var cropped: Bitmap? = null
            var scaled: Bitmap? = null
            try {
                val side = minOf(decoded.width, decoded.height)
                if (side <= 0) return@runCatching null
                val left = ((decoded.width - side) / 2).coerceAtLeast(0)
                val top = ((decoded.height - side) / 2).coerceAtLeast(0)

                cropped = if (decoded.width == side && decoded.height == side) {
                    decoded
                } else {
                    Bitmap.createBitmap(decoded, left, top, side, side)
                }

                scaled = if (cropped.width == targetSize && cropped.height == targetSize) {
                    cropped
                } else {
                    Bitmap.createScaledBitmap(cropped, targetSize, targetSize, true)
                }

                val out = ByteArrayOutputStream(64 * 1024)
                val compressed = scaled.compress(Bitmap.CompressFormat.JPEG, 92, out)
                if (compressed) out.toByteArray() else null
            } finally {
                if (scaled != null && scaled !== cropped && scaled !== decoded) {
                    scaled.recycle()
                }
                if (cropped != null && cropped !== decoded) {
                    cropped.recycle()
                }
                decoded.recycle()
            }
        }.onFailure { err ->
            Log.w(TAG, "prepareSquareJpegArtwork failed: ${err.localizedMessage}")
        }.getOrNull()
    }

    fun embedAudioMetadata(
        audioFile: File,
        mimeType: String,
        title: String,
        artist: String,
        album: String,
        coverJpegBytes: ByteArray?
    ): Boolean {
        if (!audioFile.exists() || audioFile.length() < 16L) return false
        val header = ByteArray(12)
        val readCount = runCatching {
            FileInputStream(audioFile).use { it.read(header) }
        }.getOrDefault(0)
        if (readCount < 8) return false

        val isMp4Header = readCount >= 8 &&
            header[4] == 'f'.code.toByte() &&
            header[5] == 't'.code.toByte() &&
            header[6] == 'y'.code.toByte() &&
            header[7] == 'p'.code.toByte()
        val isEbmlHeader = readCount >= 4 &&
            header[0] == 0x1A.toByte() &&
            header[1] == 0x45.toByte() &&
            header[2] == 0xDF.toByte() &&
            header[3] == 0xA3.toByte()
        val lowerMime = mimeType.lowercase(Locale.ROOT)
        val lowerName = audioFile.name.lowercase(Locale.ROOT)
        val isId3Header = readCount >= 3 &&
            header[0] == 'I'.code.toByte() &&
            header[1] == 'D'.code.toByte() &&
            header[2] == '3'.code.toByte()
        val isMp3FrameSync = readCount >= 2 &&
            (header[0].toInt() and 0xFF) == 0xFF &&
            (header[1].toInt() and 0xE0) == 0xE0

        return when {
            isEbmlHeader -> {
                Log.d(TAG, "Skipping cover/tag embedding for WebM/EBML stream: ${audioFile.name}")
                false
            }
            isMp4Header || lowerMime.contains("mp4") || lowerMime.contains("m4a") || lowerMime.contains("aac") || lowerName.endsWith(".m4a") -> {
                embedMp4Metadata(
                    audioFile = audioFile,
                    title = title,
                    artist = artist,
                    album = album,
                    coverJpegBytes = coverJpegBytes
                )
            }
            isId3Header || isMp3FrameSync || lowerMime.contains("mpeg") || lowerMime.contains("mp3") || lowerName.endsWith(".mp3") -> {
                embedMp3Metadata(
                    audioFile = audioFile,
                    title = title,
                    artist = artist,
                    album = album,
                    coverJpegBytes = coverJpegBytes
                )
            }
            else -> {
                Log.d(TAG, "Unsupported container for metadata embed (mime=$mimeType): ${audioFile.name}")
                false
            }
        }
    }

    internal fun embedMp4Metadata(
        audioFile: File,
        title: String,
        artist: String,
        album: String,
        coverJpegBytes: ByteArray?
    ): Boolean {
        val tempFile = File(audioFile.parentFile, "${audioFile.name}.tagtmp")
        return try {
            val fileLength = audioFile.length()
            RandomAccessFile(audioFile, "r").use { raf ->
                val topBoxes = readTopLevelMp4Boxes(raf, fileLength)
                val moovBox = topBoxes.firstOrNull { it.type == "moov" } ?: return false
                if (moovBox.size > MAX_MOOV_BYTES) return false

                val moovBytes = ByteArray(moovBox.size.toInt())
                raf.seek(moovBox.start)
                raf.readFully(moovBytes)

                val rebuiltMoov = buildPatchedMoov(
                    oldMoovBytes = moovBytes,
                    oldMoovHeaderSize = moovBox.headerSize,
                    title = title,
                    artist = artist,
                    album = album,
                    coverJpegBytes = coverJpegBytes
                )

                val delta = rebuiltMoov.size.toLong() - moovBox.size
                if (moovBox.end < fileLength && delta != 0L) {
                    patchMoovChunkOffsets(
                        moovBytes = rebuiltMoov,
                        boxStart = 0,
                        threshold = moovBox.end,
                        delta = delta
                    )
                }

                FileOutputStream(tempFile, false).use { out ->
                    // 1. Copy everything before moov
                    copyFileRange(raf, 0L, moovBox.start, out)
                    // 2. Write patched moov
                    out.write(rebuiltMoov)
                    // 3. Copy trailing boxes (mdat / sidx / moof), patching tfhd base_data_offset if present
                    var cursor = moovBox.end
                    for (box in topBoxes) {
                        if (box.start < moovBox.end) continue
                        if (box.start > cursor) {
                            copyFileRange(raf, cursor, box.start - cursor, out)
                        }
                        if (box.type == "moof" && delta != 0L && box.size <= MAX_MOOF_BYTES) {
                            val moofBuf = ByteArray(box.size.toInt())
                            raf.seek(box.start)
                            raf.readFully(moofBuf)
                            patchMoofBaseDataOffsets(moofBuf, moovBox.end, delta)
                            out.write(moofBuf)
                        } else {
                            copyFileRange(raf, box.start, box.size, out)
                        }
                        cursor = box.end
                    }
                    if (cursor < fileLength) {
                        copyFileRange(raf, cursor, fileLength - cursor, out)
                    }
                    out.flush()
                }
            }

            if (!verifyMp4FileValid(tempFile)) {
                tempFile.delete()
                return false
            }
            if (!replaceFileAtomically(tempFile, audioFile)) {
                tempFile.delete()
                return false
            }
            true
        } catch (t: Throwable) {
            Log.w(TAG, "MP4 embed failed for ${audioFile.name}: ${t.localizedMessage}")
            runCatching { tempFile.delete() }
            false
        }
    }

    internal fun embedMp3Metadata(
        audioFile: File,
        title: String,
        artist: String,
        album: String,
        coverJpegBytes: ByteArray?
    ): Boolean {
        val tempFile = File(audioFile.parentFile, "${audioFile.name}.tagtmp")
        return try {
            val fileLength = audioFile.length()
            val audioDataStart = RandomAccessFile(audioFile, "r").use { raf ->
                detectId3v2EndOffset(raf, fileLength)
            }
            val framesOut = ByteArrayOutputStream(8192 + (coverJpegBytes?.size ?: 0))
            if (title.isNotBlank()) {
                framesOut.write(buildId3TextFrame("TIT2", title))
            }
            if (artist.isNotBlank()) {
                framesOut.write(buildId3TextFrame("TPE1", artist))
            }
            if (album.isNotBlank()) {
                framesOut.write(buildId3TextFrame("TALB", album))
            }
            if (coverJpegBytes != null && coverJpegBytes.isNotEmpty()) {
                framesOut.write(buildId3ApicFrame(coverJpegBytes))
            }
            val frameBytes = framesOut.toByteArray()
            if (frameBytes.isEmpty()) return false

            val header = ByteArray(10)
            header[0] = 'I'.code.toByte()
            header[1] = 'D'.code.toByte()
            header[2] = '3'.code.toByte()
            header[3] = 0x03 // ID3v2.3
            header[4] = 0x00
            header[5] = 0x00
            writeSyncSafeInt(header, 6, frameBytes.size)

            FileOutputStream(tempFile, false).use { out ->
                out.write(header)
                out.write(frameBytes)
                RandomAccessFile(audioFile, "r").use { raf ->
                    copyFileRange(raf, audioDataStart, fileLength - audioDataStart, out)
                }
                out.flush()
            }

            if (tempFile.length() <= header.size + frameBytes.size) {
                tempFile.delete()
                return false
            }
            if (!replaceFileAtomically(tempFile, audioFile)) {
                tempFile.delete()
                return false
            }
            true
        } catch (t: Throwable) {
            Log.w(TAG, "MP3 embed failed for ${audioFile.name}: ${t.localizedMessage}")
            runCatching { tempFile.delete() }
            false
        }
    }

    private data class DiskMp4Box(
        val start: Long,
        val size: Long,
        val headerSize: Int,
        val type: String
    ) {
        val end: Long get() = start + size
    }

    private data class MemMp4Box(
        val start: Int,
        val size: Int,
        val headerSize: Int,
        val typeBytes: ByteArray
    ) {
        val end: Int get() = start + size
        val typeAscii: String get() = String(typeBytes, Charsets.ISO_8859_1)
    }

    private fun readTopLevelMp4Boxes(raf: RandomAccessFile, fileLength: Long): List<DiskMp4Box> {
        val list = mutableListOf<DiskMp4Box>()
        var pos = 0L
        while (pos + 8L <= fileLength) {
            raf.seek(pos)
            val size32 = (raf.readInt().toLong() and 0xFFFFFFFFL)
            val typeBuf = ByteArray(4)
            raf.readFully(typeBuf)
            val type = String(typeBuf, Charsets.ISO_8859_1)
            var headerSize = 8
            val actualSize = when (size32) {
                1L -> {
                    if (pos + 16L > fileLength) break
                    headerSize = 16
                    raf.readLong()
                }
                0L -> fileLength - pos
                else -> size32
            }
            if (actualSize < headerSize || pos + actualSize > fileLength) break
            list += DiskMp4Box(pos, actualSize, headerSize, type)
            pos += actualSize
        }
        return list
    }

    private fun verifyMp4FileValid(file: File): Boolean {
        if (!file.exists() || file.length() < 16L) return false
        return runCatching {
            RandomAccessFile(file, "r").use { raf ->
                val boxes = readTopLevelMp4Boxes(raf, file.length())
                boxes.any { it.type == "ftyp" } && boxes.any { it.type == "moov" }
            }
        }.getOrDefault(false)
    }

    private fun parseMemBoxes(buf: ByteArray, start: Int, end: Int): List<MemMp4Box> {
        val result = mutableListOf<MemMp4Box>()
        var pos = start
        while (pos + 8 <= end) {
            val size32 = readUInt32(buf, pos)
            val typeBytes = buf.copyOfRange(pos + 4, pos + 8)
            var headerSize = 8
            val boxSizeLong = when (size32) {
                1L -> {
                    if (pos + 16 > end) break
                    headerSize = 16
                    readInt64(buf, pos + 8)
                }
                0L -> (end - pos).toLong()
                else -> size32
            }
            if (boxSizeLong < headerSize || pos + boxSizeLong > end || boxSizeLong > Int.MAX_VALUE) break
            val sizeInt = boxSizeLong.toInt()
            result += MemMp4Box(pos, sizeInt, headerSize, typeBytes)
            pos += sizeInt
        }
        return result
    }

    private fun buildPatchedMoov(
        oldMoovBytes: ByteArray,
        oldMoovHeaderSize: Int,
        title: String,
        artist: String,
        album: String,
        coverJpegBytes: ByteArray?
    ): ByteArray {
        val moovChildren = parseMemBoxes(oldMoovBytes, oldMoovHeaderSize, oldMoovBytes.size)
        val existingUdta = moovChildren.firstOrNull { it.typeAscii == "udta" }
        val newUdtaBytes = buildPatchedUdta(
            existingUdtaSlice = existingUdta?.let { oldMoovBytes.copyOfRange(it.start + it.headerSize, it.end) },
            title = title,
            artist = artist,
            album = album,
            coverJpegBytes = coverJpegBytes
        )

        val moovPayload = ByteArrayOutputStream(oldMoovBytes.size + newUdtaBytes.size)
        for (child in moovChildren) {
            if (child.typeAscii == "udta") continue
            moovPayload.write(oldMoovBytes, child.start, child.size)
        }
        moovPayload.write(newUdtaBytes)
        return wrapAtom("moov".toByteArray(Charsets.US_ASCII), moovPayload.toByteArray())
    }

    private fun buildPatchedUdta(
        existingUdtaSlice: ByteArray?,
        title: String,
        artist: String,
        album: String,
        coverJpegBytes: ByteArray?
    ): ByteArray {
        val existingChildren = if (existingUdtaSlice != null) {
            parseMemBoxes(existingUdtaSlice, 0, existingUdtaSlice.size)
        } else {
            emptyList()
        }
        val existingMeta = existingChildren.firstOrNull { it.typeAscii == "meta" }
        val metaSlice = existingMeta?.let {
            existingUdtaSlice!!.copyOfRange(it.start + it.headerSize, it.end)
        }
        val newMetaBytes = buildPatchedMeta(
            existingMetaSlice = metaSlice,
            title = title,
            artist = artist,
            album = album,
            coverJpegBytes = coverJpegBytes
        )

        val udtaPayload = ByteArrayOutputStream(newMetaBytes.size + (existingUdtaSlice?.size ?: 0))
        if (existingUdtaSlice != null) {
            for (child in existingChildren) {
                if (child.typeAscii == "meta") continue
                udtaPayload.write(existingUdtaSlice, child.start, child.size)
            }
        }
        udtaPayload.write(newMetaBytes)
        return wrapAtom("udta".toByteArray(Charsets.US_ASCII), udtaPayload.toByteArray())
    }

    private fun buildPatchedMeta(
        existingMetaSlice: ByteArray?,
        title: String,
        artist: String,
        album: String,
        coverJpegBytes: ByteArray?
    ): ByteArray {
        // QuickTime/ISO 'meta' is a FullBox: 4 bytes version(0)+flags(0) followed by child boxes
        val hasFullBoxHeader = existingMetaSlice != null && existingMetaSlice.size >= 4
        val metaChildren = if (hasFullBoxHeader) {
            val direct = parseMemBoxes(existingMetaSlice!!, 4, existingMetaSlice.size)
            if (direct.isNotEmpty() || existingMetaSlice.size <= 12) {
                direct
            } else {
                // Rare legacy QuickTime meta without FullBox 4 zero bytes
                parseMemBoxes(existingMetaSlice, 0, existingMetaSlice.size)
            }
        } else {
            emptyList()
        }

        val existingHdlr = metaChildren.firstOrNull { it.typeAscii == "hdlr" }
        val existingIlst = metaChildren.firstOrNull { it.typeAscii == "ilst" }
        val preservedIlstBytes = ByteArrayOutputStream()
        if (existingIlst != null && existingMetaSlice != null) {
            val ilstChildren = parseMemBoxes(
                existingMetaSlice,
                existingIlst.start + existingIlst.headerSize,
                existingIlst.end
            )
            for (item in ilstChildren) {
                val t = item.typeBytes
                if (t.contentEquals(ATOM_CNAM) ||
                    t.contentEquals(ATOM_CART) ||
                    t.contentEquals(ATOM_CALB) ||
                    t.contentEquals(ATOM_COVR)
                ) {
                    continue
                }
                preservedIlstBytes.write(existingMetaSlice, item.start, item.size)
            }
        }

        val ilstPayload = ByteArrayOutputStream(preservedIlstBytes.size() + 1024 + (coverJpegBytes?.size ?: 0))
        ilstPayload.write(preservedIlstBytes.toByteArray())
        if (title.isNotBlank()) {
            ilstPayload.write(buildItunesTextItem(ATOM_CNAM, title))
        }
        if (artist.isNotBlank()) {
            ilstPayload.write(buildItunesTextItem(ATOM_CART, artist))
        }
        if (album.isNotBlank()) {
            ilstPayload.write(buildItunesTextItem(ATOM_CALB, album))
        }
        if (coverJpegBytes != null && coverJpegBytes.isNotEmpty()) {
            ilstPayload.write(buildItunesCoverItem(coverJpegBytes))
        }
        val ilstBox = wrapAtom("ilst".toByteArray(Charsets.US_ASCII), ilstPayload.toByteArray())

        val hdlrBox = if (existingHdlr != null && existingMetaSlice != null) {
            existingMetaSlice.copyOfRange(existingHdlr.start, existingHdlr.end)
        } else {
            buildMdirApplHdlrBox()
        }

        val metaPayload = ByteArrayOutputStream(4 + hdlrBox.size + ilstBox.size + 64)
        // FullBox version = 0, flags = 0
        metaPayload.write(byteArrayOf(0, 0, 0, 0))
        metaPayload.write(hdlrBox)
        for (child in metaChildren) {
            val name = child.typeAscii
            if (name == "hdlr" || name == "ilst") continue
            metaPayload.write(existingMetaSlice!!, child.start, child.size)
        }
        metaPayload.write(ilstBox)
        return wrapAtom("meta".toByteArray(Charsets.US_ASCII), metaPayload.toByteArray())
    }

    private fun buildMdirApplHdlrBox(): ByteArray {
        val payload = ByteArrayOutputStream(26)
        payload.write(byteArrayOf(0, 0, 0, 0)) // version/flags
        payload.write(byteArrayOf(0, 0, 0, 0)) // pre_defined
        payload.write("mdir".toByteArray(Charsets.US_ASCII))
        payload.write("appl".toByteArray(Charsets.US_ASCII))
        payload.write(ByteArray(8)) // reserved flags/mask
        payload.write(0) // null-terminated name
        return wrapAtom("hdlr".toByteArray(Charsets.US_ASCII), payload.toByteArray())
    }

    private fun buildItunesTextItem(tag4cc: ByteArray, value: String): ByteArray {
        val utf8 = value.toByteArray(Charsets.UTF_8)
        val dataBox = buildItunesDataBox(dataType = 1, valueBytes = utf8)
        return wrapAtom(tag4cc, dataBox)
    }

    private fun buildItunesCoverItem(jpegBytes: ByteArray): ByteArray {
        // Type 13 = JPEG per iTunes/MP4 covr specification
        val dataBox = buildItunesDataBox(dataType = 13, valueBytes = jpegBytes)
        return wrapAtom(ATOM_COVR, dataBox)
    }

    private fun buildItunesDataBox(dataType: Int, valueBytes: ByteArray): ByteArray {
        val payload = ByteArray(8 + valueBytes.size)
        writeInt32(payload, 0, dataType) // type indicator (e.g. 1 = UTF-8, 13 = JPEG)
        writeInt32(payload, 4, 0) // locale = 0
        System.arraycopy(valueBytes, 0, payload, 8, valueBytes.size)
        return wrapAtom("data".toByteArray(Charsets.US_ASCII), payload)
    }

    private fun wrapAtom(type4cc: ByteArray, payload: ByteArray): ByteArray {
        val out = ByteArray(8 + payload.size)
        writeInt32(out, 0, out.size)
        System.arraycopy(type4cc, 0, out, 4, 4)
        System.arraycopy(payload, 0, out, 8, payload.size)
        return out
    }

    private fun patchMoovChunkOffsets(
        moovBytes: ByteArray,
        boxStart: Int,
        threshold: Long,
        delta: Long
    ) {
        if (boxStart + 8 > moovBytes.size) return
        val size32 = readUInt32(moovBytes, boxStart)
        val type = String(moovBytes, boxStart + 4, 4, Charsets.ISO_8859_1)
        val headerSize = if (size32 == 1L) 16 else 8
        val boxEndLong = if (size32 == 1L) {
            boxStart + readInt64(moovBytes, boxStart + 8)
        } else {
            boxStart + size32
        }
        val boxEnd = boxEndLong.coerceAtMost(moovBytes.size.toLong()).toInt()
        val payloadStart = boxStart + headerSize

        when (type) {
            in MP4_CONTAINER_ATOMS -> {
                var pos = payloadStart
                while (pos + 8 <= boxEnd) {
                    val cSize = readUInt32(moovBytes, pos)
                    val cLen = when (cSize) {
                        1L -> if (pos + 16 <= boxEnd) readInt64(moovBytes, pos + 8) else 0L
                        0L -> (boxEnd - pos).toLong()
                        else -> cSize
                    }
                    if (cLen < 8L || pos + cLen > boxEnd) break
                    patchMoovChunkOffsets(moovBytes, pos, threshold, delta)
                    pos += cLen.toInt()
                }
            }
            "stco" -> {
                if (payloadStart + 8 <= boxEnd) {
                    val count = readUInt32(moovBytes, payloadStart + 4).toInt()
                    val entriesStart = payloadStart + 8
                    for (i in 0 until count) {
                        val offPos = entriesStart + i * 4
                        if (offPos + 4 > boxEnd) break
                        val oldOff = readUInt32(moovBytes, offPos)
                        if (oldOff >= threshold) {
                            val newOff = (oldOff + delta).coerceIn(0L, 0xFFFFFFFFL)
                            writeInt32(moovBytes, offPos, newOff.toInt())
                        }
                    }
                }
            }
            "co64" -> {
                if (payloadStart + 8 <= boxEnd) {
                    val count = readUInt32(moovBytes, payloadStart + 4).toInt()
                    val entriesStart = payloadStart + 8
                    for (i in 0 until count) {
                        val offPos = entriesStart + i * 8
                        if (offPos + 8 > boxEnd) break
                        val oldOff = readInt64(moovBytes, offPos)
                        if (oldOff >= threshold) {
                            writeInt64(moovBytes, offPos, oldOff + delta)
                        }
                    }
                }
            }
        }
    }

    private fun patchMoofBaseDataOffsets(
        moofBytes: ByteArray,
        threshold: Long,
        delta: Long
    ) {
        val moofBoxes = parseMemBoxes(moofBytes, 8, moofBytes.size)
        for (child in moofBoxes) {
            if (child.typeAscii == "traf") {
                val trafChildren = parseMemBoxes(moofBytes, child.start + child.headerSize, child.end)
                for (tc in trafChildren) {
                    if (tc.typeAscii == "tfhd") {
                        val p = tc.start + tc.headerSize
                        if (p + 8 <= tc.end) {
                            val tfFlags = readUInt32(moofBytes, p) and 0x00FFFFFFL
                            val hasBaseDataOffset = (tfFlags and 0x000001L) != 0L
                            if (hasBaseDataOffset && p + 16 <= tc.end) {
                                val oldBase = readInt64(moofBytes, p + 8)
                                if (oldBase >= threshold) {
                                    writeInt64(moofBytes, p + 8, oldBase + delta)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun detectId3v2EndOffset(raf: RandomAccessFile, fileLength: Long): Long {
        if (fileLength < 10L) return 0L
        val header = ByteArray(10)
        raf.seek(0L)
        raf.readFully(header)
        if (header[0] != 'I'.code.toByte() ||
            header[1] != 'D'.code.toByte() ||
            header[2] != '3'.code.toByte()
        ) {
            return 0L
        }
        val flags = header[5].toInt() and 0xFF
        val tagSize = ((header[6].toInt() and 0x7F) shl 21) or
            ((header[7].toInt() and 0x7F) shl 14) or
            ((header[8].toInt() and 0x7F) shl 7) or
            (header[9].toInt() and 0x7F)
        val hasFooter = (flags and 0x10) != 0
        val total = 10L + tagSize.toLong() + (if (hasFooter) 10L else 0L)
        return total.coerceIn(0L, fileLength)
    }

    private fun buildId3TextFrame(frameId: String, text: String): ByteArray {
        val utf16Le = text.toByteArray(Charset.forName("UTF-16LE"))
        // Encoding 0x01 (UTF-16 with BOM) + BOM (0xFF, 0xFE) + UTF-16LE bytes
        val payload = ByteArray(3 + utf16Le.size)
        payload[0] = 0x01
        payload[1] = 0xFF.toByte()
        payload[2] = 0xFE.toByte()
        System.arraycopy(utf16Le, 0, payload, 3, utf16Le.size)
        return wrapId3Frame(frameId, payload)
    }

    private fun buildId3ApicFrame(jpegBytes: ByteArray): ByteArray {
        val mimeBytes = "image/jpeg".toByteArray(Charsets.ISO_8859_1)
        // encoding(0x00) + "image/jpeg\0" + pictureType(0x03 Cover Front) + description("\0") + imageBytes
        val headerLen = 1 + mimeBytes.size + 1 + 1 + 1
        val payload = ByteArray(headerLen + jpegBytes.size)
        var pos = 0
        payload[pos++] = 0x00
        System.arraycopy(mimeBytes, 0, payload, pos, mimeBytes.size)
        pos += mimeBytes.size
        payload[pos++] = 0x00 // null terminator for mime
        payload[pos++] = 0x03 // Front Cover
        payload[pos++] = 0x00 // null terminator for empty description
        System.arraycopy(jpegBytes, 0, payload, pos, jpegBytes.size)
        return wrapId3Frame("APIC", payload)
    }

    private fun wrapId3Frame(frameId: String, payload: ByteArray): ByteArray {
        val out = ByteArray(10 + payload.size)
        val idBytes = frameId.toByteArray(Charsets.ISO_8859_1)
        System.arraycopy(idBytes, 0, out, 0, 4)
        // ID3v2.3 uses big-endian 32-bit frame size
        writeInt32(out, 4, payload.size)
        out[8] = 0
        out[9] = 0
        System.arraycopy(payload, 0, out, 10, payload.size)
        return out
    }

    private fun writeSyncSafeInt(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = ((value ushr 21) and 0x7F).toByte()
        buf[offset + 1] = ((value ushr 14) and 0x7F).toByte()
        buf[offset + 2] = ((value ushr 7) and 0x7F).toByte()
        buf[offset + 3] = (value and 0x7F).toByte()
    }

    private fun copyFileRange(
        raf: RandomAccessFile,
        offset: Long,
        length: Long,
        out: FileOutputStream
    ) {
        if (length <= 0L) return
        raf.seek(offset)
        val buf = ByteArray(32 * 1024)
        var remaining = length
        while (remaining > 0L) {
            val toRead = minOf(remaining, buf.size.toLong()).toInt()
            val read = raf.read(buf, 0, toRead)
            if (read <= 0) break
            out.write(buf, 0, read)
            remaining -= read.toLong()
        }
    }

    private fun replaceFileAtomically(tempFile: File, targetFile: File): Boolean {
        if (targetFile.exists() && !targetFile.delete()) {
            // Fallback: copy temp bytes directly over target if delete fails
            runCatching {
                tempFile.inputStream().use { input ->
                    FileOutputStream(targetFile, false).use { out ->
                        input.copyTo(out)
                        out.flush()
                    }
                }
                tempFile.delete()
                return true
            }
            return false
        }
        if (tempFile.renameTo(targetFile)) {
            return true
        }
        return runCatching {
            tempFile.inputStream().use { input ->
                FileOutputStream(targetFile, false).use { out ->
                    input.copyTo(out)
                    out.flush()
                }
            }
            tempFile.delete()
            true
        }.getOrDefault(false)
    }

    private fun readUInt32(buf: ByteArray, offset: Int): Long =
        ((buf[offset].toLong() and 0xFFL) shl 24) or
            ((buf[offset + 1].toLong() and 0xFFL) shl 16) or
            ((buf[offset + 2].toLong() and 0xFFL) shl 8) or
            (buf[offset + 3].toLong() and 0xFFL)

    private fun readInt64(buf: ByteArray, offset: Int): Long =
        ((buf[offset].toLong() and 0xFFL) shl 56) or
            ((buf[offset + 1].toLong() and 0xFFL) shl 48) or
            ((buf[offset + 2].toLong() and 0xFFL) shl 40) or
            ((buf[offset + 3].toLong() and 0xFFL) shl 32) or
            ((buf[offset + 4].toLong() and 0xFFL) shl 24) or
            ((buf[offset + 5].toLong() and 0xFFL) shl 16) or
            ((buf[offset + 6].toLong() and 0xFFL) shl 8) or
            (buf[offset + 7].toLong() and 0xFFL)

    private fun writeInt32(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = ((value ushr 24) and 0xFF).toByte()
        buf[offset + 1] = ((value ushr 16) and 0xFF).toByte()
        buf[offset + 2] = ((value ushr 8) and 0xFF).toByte()
        buf[offset + 3] = (value and 0xFF).toByte()
    }

    private fun writeInt64(buf: ByteArray, offset: Int, value: Long) {
        buf[offset] = ((value ushr 56) and 0xFF).toByte()
        buf[offset + 1] = ((value ushr 48) and 0xFF).toByte()
        buf[offset + 2] = ((value ushr 40) and 0xFF).toByte()
        buf[offset + 3] = ((value ushr 32) and 0xFF).toByte()
        buf[offset + 4] = ((value ushr 24) and 0xFF).toByte()
        buf[offset + 5] = ((value ushr 16) and 0xFF).toByte()
        buf[offset + 6] = ((value ushr 8) and 0xFF).toByte()
        buf[offset + 7] = (value and 0xFF).toByte()
    }
}
