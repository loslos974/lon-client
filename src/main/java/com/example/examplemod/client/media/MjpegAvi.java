package com.example.examplemod.client.media;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** A real Motion-JPEG video file. Players such as VLC and Movies open it. */
public final class MjpegAvi implements AutoCloseable {
    private final RandomAccessFile file;
    private final int width;
    private final int height;
    private final int fps;
    private final long riffSizePos;
    private final long frameCountPos;
    private final long streamLengthPos;
    private final long moviSizePos;
    private final long moviFourccPos;
    private final List<Integer> offsets = new ArrayList<>();
    private final List<Integer> sizes = new ArrayList<>();
    private int frames;
    private boolean closed;

    public MjpegAvi(Path path, int width, int height, int fps) throws IOException {
        this.file = new RandomAccessFile(path.toFile(), "rw");
        this.file.setLength(0);
        this.width = width;
        this.height = height;
        this.fps = Math.max(1, fps);
        this.writeFourcc("RIFF");
        this.riffSizePos = this.file.getFilePointer();
        this.writeInt(0);
        this.writeFourcc("AVI ");
        this.writeFourcc("LIST");
        this.writeInt(192);
        this.writeFourcc("hdrl");
        this.writeFourcc("avih");
        this.writeInt(56);
        this.writeInt(1_000_000 / this.fps);
        this.writeInt(width * height * this.fps);
        this.writeInt(0);
        this.writeInt(0x10);
        this.frameCountPos = this.file.getFilePointer();
        this.writeInt(0);
        this.writeInt(0);
        this.writeInt(1);
        this.writeInt(width * height);
        this.writeInt(width);
        this.writeInt(height);
        this.writeInt(0);
        this.writeInt(0);
        this.writeInt(0);
        this.writeInt(0);
        this.writeFourcc("LIST");
        this.writeInt(116);
        this.writeFourcc("strl");
        this.writeFourcc("strh");
        this.writeInt(56);
        this.writeFourcc("vids");
        this.writeFourcc("MJPG");
        this.writeInt(0);
        this.writeShort(0);
        this.writeShort(0);
        this.writeInt(0);
        this.writeInt(1);
        this.writeInt(this.fps);
        this.writeInt(0);
        this.streamLengthPos = this.file.getFilePointer();
        this.writeInt(0);
        this.writeInt(width * height);
        this.writeInt(-1);
        this.writeInt(0);
        this.writeShort(0);
        this.writeShort(0);
        this.writeShort(width);
        this.writeShort(height);
        this.writeFourcc("strf");
        this.writeInt(40);
        this.writeInt(40);
        this.writeInt(width);
        this.writeInt(height);
        this.writeShort(1);
        this.writeShort(24);
        this.writeFourcc("MJPG");
        this.writeInt(width * height * 3);
        this.writeInt(0);
        this.writeInt(0);
        this.writeInt(0);
        this.writeInt(0);
        this.writeFourcc("LIST");
        this.moviSizePos = this.file.getFilePointer();
        this.writeInt(0);
        this.moviFourccPos = this.file.getFilePointer();
        this.writeFourcc("movi");
    }

    public synchronized void frame(byte[] jpeg) throws IOException {
        if (this.closed || jpeg == null || jpeg.length == 0) {
            return;
        }
        long chunk = this.file.getFilePointer();
        this.writeFourcc("00dc");
        this.writeInt(jpeg.length);
        this.offsets.add((int) (chunk - this.moviFourccPos));
        this.sizes.add(jpeg.length);
        this.file.write(jpeg);
        if ((jpeg.length & 1) == 1) {
            this.file.write(0);
        }
        this.frames++;
    }

    @Override
    public synchronized void close() throws IOException {
        if (this.closed) {
            return;
        }
        this.closed = true;
        long moviEnd = this.file.getFilePointer();
        int moviSize = (int) (moviEnd - (this.moviSizePos + 4));
        this.writeFourcc("idx1");
        this.writeInt(this.frames * 16);
        for (int index = 0; index < this.frames; index++) {
            this.writeFourcc("00dc");
            this.writeInt(0x10);
            this.writeInt(this.offsets.get(index));
            this.writeInt(this.sizes.get(index));
        }
        long end = this.file.getFilePointer();
        this.file.seek(this.riffSizePos);
        this.writeInt((int) (end - 8));
        this.file.seek(this.frameCountPos);
        this.writeInt(this.frames);
        this.file.seek(this.streamLengthPos);
        this.writeInt(this.frames);
        this.file.seek(this.moviSizePos);
        this.writeInt(moviSize);
        this.file.close();
    }

    public int frames() {
        return this.frames;
    }

    private void writeFourcc(String value) throws IOException {
        this.file.write(value.getBytes(StandardCharsets.US_ASCII));
    }

    private void writeInt(int value) throws IOException {
        this.file.write(value & 0xFF);
        this.file.write((value >>> 8) & 0xFF);
        this.file.write((value >>> 16) & 0xFF);
        this.file.write((value >>> 24) & 0xFF);
    }

    private void writeShort(int value) throws IOException {
        this.file.write(value & 0xFF);
        this.file.write((value >>> 8) & 0xFF);
    }
}
