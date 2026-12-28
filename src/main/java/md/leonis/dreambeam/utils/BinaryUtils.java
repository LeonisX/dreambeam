package md.leonis.dreambeam.utils;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.function.BooleanSupplier;
import java.util.function.LongConsumer;
import java.util.zip.CRC32;

import static md.leonis.dreambeam.statik.Config.str;

public class BinaryUtils {

    private static final int BLOCK_SIZE = 1024 * 128;

    public static String crc32String(byte[] bytes) {
        return StringUtils.formatHex(crc32(bytes));
    }

    public static int crc32(byte[] bytes) {
        CRC32 crc = new CRC32();
        crc.update(bytes);
        return (int) crc.getValue();
    }

    /**
     * Reads the file by blocks, so it can be interrupted, and its size is not limited by the memory.
     *
     * @param size      expected size, a file read only partially is an error
     * @param isRunning when it returns false, the reading stops, and the result makes no sense
     * @param progress  gets the number of bytes read so far
     */
    public static int crc32(Path path, long size, BooleanSupplier isRunning, LongConsumer progress) throws IOException {
        CRC32 crc = new CRC32();
        long completed = 0;

        try (SeekableByteChannel channel = Files.newByteChannel(path, StandardOpenOption.READ)) {
            ByteBuffer buffer = ByteBuffer.allocate(BLOCK_SIZE);
            while (isRunning.getAsBoolean() && channel.read(buffer) > 0) {
                buffer.flip();
                completed += buffer.remaining();
                crc.update(buffer);
                buffer.clear();
                progress.accept(completed);
            }
        }

        if (isRunning.getAsBoolean() && completed != size) {
            throw new IOException(String.format("%s: %s: %s != %s !", path, str("view.size.is.different.error"), completed, size));
        }

        return (int) crc.getValue();
    }
}
