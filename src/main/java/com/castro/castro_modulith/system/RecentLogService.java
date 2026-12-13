package com.castro.castro_modulith.system;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

@Service
public class RecentLogService {
    static final int MAX_BYTES = 256 * 1024;
    static final int MAX_LINES = 1000;

    private final Path logFile;

    public RecentLogService(@Value("${logging.file.name}") String logFile) {
        this.logFile = Path.of(logFile);
    }

    public String recentLogs() throws IOException {
        byte[] bytes;
        boolean truncated;
        try (SeekableByteChannel channel = Files.newByteChannel(logFile, StandardOpenOption.READ)) {
            long size = channel.size();
            truncated = size > MAX_BYTES;
            channel.position(Math.max(0, size - MAX_BYTES));
            ByteBuffer buffer = ByteBuffer.allocate((int) Math.min(size, MAX_BYTES));
            while (buffer.hasRemaining() && channel.read(buffer) > 0) {
                // The active log can be truncated or rotated while it is being read.
            }
            bytes = new byte[buffer.position()];
            buffer.flip();
            buffer.get(bytes);
        } catch (NoSuchFileException exception) {
            return "";
        }

        int start = 0;
        if (truncated) {
            while (start < bytes.length && bytes[start++] != '\n') {
                // Discard the partial first line, including any partial UTF-8 character.
            }
        }
        int lines = 0;
        for (int i = bytes.length - 1; i >= start; i--) {
            if (bytes[i] == '\n' && i < bytes.length - 1 && ++lines == MAX_LINES) {
                start = i + 1;
                break;
            }
        }
        return new String(bytes, start, bytes.length - start, StandardCharsets.UTF_8);
    }
}