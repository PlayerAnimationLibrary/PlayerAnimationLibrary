package com.zigythebird.playeranimcore.animation;

import com.zigythebird.playeranimcore.network.NetworkUtils;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufOutputStream;
import io.netty.buffer.Unpooled;
import org.jetbrains.annotations.Nullable;
import org.redlance.smalt.MediaException;
import org.redlance.smalt.MediaLimits;
import org.redlance.smalt.image.DecodedPixels;
import org.redlance.smalt.image.ImageDecoderOptions;
import org.redlance.smalt.image.ImageFormat;
import org.redlance.smalt.image.ImageInfo;
import org.redlance.smalt.image.PixelTarget;
import org.redlance.smalt.image.jxl.JxlDecoder;
import org.redlance.smalt.image.jxl.JxlEncoder;
import org.redlance.smalt.image.jxl.JxlEncoderOptions;
import org.redlance.smalt.image.png.PngDecoder;
import org.redlance.smalt.image.png.PngEncoder;
import org.redlance.smalt.image.png.PngEncoderOptions;
import org.redlance.smalt.io.MediaSink;
import org.redlance.smalt.io.MediaSource;
import org.redlance.smalt.io.StreamSourceOptions;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.foreign.MemorySegment;
import java.nio.ByteBuffer;

/**
 * An image of an animation, a bone texture or an icon, decoded once from a PNG or JPEG XL file.
 * The pixels live in direct memory as packed 8-bit RGBA, row after row, for as long as the image.
 */
public final class AnimationImage {
    private static final JxlEncoderOptions NETWORK_ENCODING = JxlEncoderOptions.lossless().toBuilder().effort(9).build();
    private static final String NOT_PNG_OR_JXL = "Not a PNG or JPEG XL image";

    private final int width;
    private final int height;
    private final boolean alpha;
    private final ByteBuffer pixels;
    /**
     * The file a received image came in, or the pixels of an image decoded from a file, encoded on the first send.
     */
    private volatile @Nullable Encoded network;

    /**
     * A PNG or JPEG XL file, kept in a buffer that cannot be changed or released through this record.
     *
     * @param bytes the file, from its reader index to its writer index
     * @param format {@link ImageFormat#PNG} or {@link ImageFormat#JXL}
     */
    public record Encoded(ByteBuf bytes, ImageFormat format) {
        /**
         * @throws IllegalArgumentException if the format is neither
         */
        public Encoded {
            if (format != ImageFormat.PNG && format != ImageFormat.JXL) {
                throw new IllegalArgumentException(NOT_PNG_OR_JXL);
            }
            bytes = Unpooled.unreleasableBuffer(bytes.duplicate().asReadOnly());
        }

        /**
         * @return a read-only view of the file, with indices of its own, which {@link ByteBuf#release()} leaves alone
         */
        @Override
        public ByteBuf bytes() {
            return this.bytes.duplicate();
        }
    }

    /**
     * @throws IllegalArgumentException if the format is neither PNG nor JPEG XL
     */
    private AnimationImage(MediaSource file, ImageFormat format, MediaLimits limits, boolean received) {
        ImageDecoderOptions options = ImageDecoderOptions.builder()
                .limits(limits)
                .exact(received)
                .boundedWork(received)
                .build();
        Allocation target = new Allocation();
        DecodedPixels decoded = switch (format) {
            case PNG -> PngDecoder.decodeInto(file, options, target);
            case JXL -> JxlDecoder.decodeInto(file, options, target);
            default -> throw new IllegalArgumentException(NOT_PNG_OR_JXL);
        };
        this.width = decoded.width();
        this.height = decoded.height();
        this.alpha = decoded.hasAlpha();
        this.pixels = target.pixels;
    }

    private static MediaLimits.Builder limits(long maxPixels) {
        if (maxPixels < 1) {
            throw new MediaException.LimitExceeded("No pixels are left for this image");
        }
        return MediaLimits.builder().maxPixels(Math.min(maxPixels, MediaLimits.DEFAULT.maxPixels()));
    }

    /**
     * The limits of a JPEG XL file that was not received. A frame of such a file can be larger than its image, and
     * frames that are not displayed are decoded too: every frame is held to the size of the image, and their number
     * to what one displayed frame allows.
     */
    private static MediaLimits jxlLimits(MediaSource file, long maxPixels) {
        ImageInfo info = JxlDecoder.probe(file);
        long pixels = (long) info.width() * info.height();
        if (pixels > maxPixels) {
            throw new MediaException.LimitExceeded("Image of " + info.width() + "x" + info.height() + " is over the " + maxPixels + " pixels allowed");
        }
        return limits(pixels).maxFrames(1).build();
    }

    /**
     * Decodes a PNG or JPEG XL file that was not received, of at most {@link NetworkUtils#MAX_TEXTURE_PIXELS} pixels.
     * A JPEG XL file is read by {@link #jxlLimits} before the decoder reads it, so both read it in memory: where the
     * source holds it, or where it is read into once.
     *
     * @throws IllegalArgumentException if the format is neither
     */
    private static AnimationImage decode(MediaSource file, ImageFormat format) {
        MediaLimits limits = limits(NetworkUtils.MAX_TEXTURE_PIXELS).build();
        if (format != ImageFormat.JXL) {
            return new AnimationImage(file, format, limits, false);
        }
        try (MediaSource memory = MediaSource.of(file.readAll(limits, true))) {
            return new AnimationImage(memory, format, jxlLimits(memory, NetworkUtils.MAX_TEXTURE_PIXELS), false);
        }
    }

    /**
     * Tells the format of a file by its signature, read through the source as the decoders read it.
     *
     * @throws IllegalArgumentException if the signature is of no image format
     */
    private static ImageFormat format(MediaSource file) {
        byte[] header = new byte[ImageFormat.DETECTION_LENGTH];
        int length = 0;
        for (int read; length < header.length && (read = file.read(length, header, length, header.length - length)) > 0; ) {
            length += read;
        }
        return ImageFormat.detect(header, length).orElseThrow(() -> new IllegalArgumentException(NOT_PNG_OR_JXL));
    }

    /**
     * Reads an image that a packet carries in its next {@code length} bytes, decoding it where the packet holds it,
     * on the calling thread. The image keeps a copy of them, to be sent as they came, so they must hold nothing but
     * the image, as {@link ImageDecoderOptions#exact()} describes, and a JPEG XL image must be coded the way
     * {@link #network()} codes one, lossless, as {@link ImageDecoderOptions#boundedWork()} describes.
     *
     * @param format {@link ImageFormat#PNG} or {@link ImageFormat#JXL}, as the packet gives it
     * @param maxPixels the most pixels the image may have
     * @throws IllegalArgumentException if the format is neither
     * @throws MediaException.LimitExceeded if the image has more pixels
     * @throws MediaException.Unsupported if the file holds more than the image, or is coded otherwise
     * @throws MediaException if the file is not a valid image of its format
     */
    public static AnimationImage read(ByteBuf buf, int length, ImageFormat format, long maxPixels) {
        ByteBuf file = buf.readSlice(length);
        AnimationImage image;
        // A received file is one frame of the size of its image, so it needs no jxlLimits
        try (MediaSource source = MediaSource.of(file.nioBuffer())) {
            image = new AnimationImage(source, format, limits(maxPixels).build(), true);
        }
        image.network = new Encoded(Unpooled.copiedBuffer(file), format);
        return image;
    }

    /**
     * Decodes a PNG or JPEG XL file, told apart by its signature, where the array holds it. Nothing of the array is
     * kept.
     *
     * @throws IllegalArgumentException if the file is neither
     * @throws MediaException.LimitExceeded if the image has more than {@link NetworkUtils#MAX_TEXTURE_PIXELS} pixels
     * @throws MediaException if the file is not a valid image of its format
     */
    public static AnimationImage decode(byte[] file) {
        try (MediaSource source = MediaSource.of(file)) {
            return decode(source, format(source));
        }
    }

    /**
     * Decodes a file of a known format as {@link #decode(byte[])} does, without telling the format by the signature.
     *
     * @param format {@link ImageFormat#PNG} or {@link ImageFormat#JXL}
     * @throws IllegalArgumentException if the format is neither
     * @throws MediaException if the file is not a valid image of that format, or too large
     */
    public static AnimationImage decode(byte[] file, ImageFormat format) {
        try (MediaSource source = MediaSource.of(file)) {
            return decode(source, format);
        }
    }

    /**
     * Decodes a PNG or JPEG XL file, told apart by its signature, where the buffer holds it: from its position to its
     * limit, which are left unchanged. Nothing of the buffer is kept.
     *
     * @throws IllegalArgumentException if the file is neither
     * @throws MediaException.LimitExceeded if the image has more than {@link NetworkUtils#MAX_TEXTURE_PIXELS} pixels
     * @throws MediaException if the file is not a valid image of its format
     */
    public static AnimationImage decode(ByteBuffer file) {
        try (MediaSource source = MediaSource.of(file)) {
            return decode(source, format(source));
        }
    }

    /**
     * Decodes a file of a known format as {@link #decode(ByteBuffer)} does, without telling the format by the
     * signature.
     *
     * @param format {@link ImageFormat#PNG} or {@link ImageFormat#JXL}
     * @throws IllegalArgumentException if the format is neither
     * @throws MediaException if the file is not a valid image of that format, or too large
     */
    public static AnimationImage decode(ByteBuffer file, ImageFormat format) {
        try (MediaSource source = MediaSource.of(file)) {
            return decode(source, format);
        }
    }

    /**
     * Decodes a PNG or JPEG XL file, told apart by its signature, from a stream read once, front to back: a PNG file
     * as the decoder needs it, a JPEG XL file, which is decoded from memory, into memory. The stream must hold nothing
     * after the file, since a JPEG XL file is read to the end of the stream and a PNG file may be read past its own.
     * Nothing of the stream is kept, and it is not closed.
     *
     * @throws IllegalArgumentException if the file is neither
     * @throws MediaException.LimitExceeded if the image has more than {@link NetworkUtils#MAX_TEXTURE_PIXELS} pixels,
     * or the file more bytes than {@link MediaLimits#maxBytes()} allows
     * @throws MediaException.Io if reading the stream fails
     * @throws MediaException if the file is not a valid image of its format
     */
    public static AnimationImage decode(InputStream stream) {
        try (MediaSource source = MediaSource.of(stream, -1, StreamSourceOptions.memoryOnly())) {
            return decode(source, format(source));
        }
    }

    /**
     * Decodes a file of a known format as {@link #decode(InputStream)} does, without telling the format by the
     * signature.
     *
     * @param format {@link ImageFormat#PNG} or {@link ImageFormat#JXL}
     * @throws IllegalArgumentException if the format is neither
     * @throws MediaException.Io if reading the stream fails
     * @throws MediaException if the file is not a valid image of that format, or too large
     */
    public static AnimationImage decode(InputStream stream, ImageFormat format) {
        try (MediaSource source = MediaSource.of(stream, -1, StreamSourceOptions.memoryOnly())) {
            return decode(source, format);
        }
    }

    public int width() {
        return this.width;
    }

    public int height() {
        return this.height;
    }

    /**
     * @return a read-only view of the pixels, valid while the image is reachable
     */
    public ByteBuffer pixels() {
        return this.pixels.asReadOnlyBuffer();
    }

    /**
     * An image decoded from a file is sent as JPEG XL encoded from its pixels on the first call, whatever the file
     * held besides them; a received one is sent as it came.
     *
     * @return the file the image is sent as
     */
    public Encoded network() {
        Encoded network = this.network;
        if (network == null) {
            synchronized (this) {
                network = this.network;
                if (network == null) {
                    ByteBuf encoded = Unpooled.buffer();
                    try (MediaSink sink = MediaSink.of(new ByteBufOutputStream(encoded))) {
                        JxlEncoder.encode(MemorySegment.ofBuffer(this.pixels), this.width, this.height, this.alpha, NETWORK_ENCODING, sink);
                    }
                    this.network = network = new Encoded(encoded, ImageFormat.JXL);
                }
            }
        }
        return network;
    }

    /**
     * Writes the image as a PNG or JPEG XL file: the file it is sent as when that file has the format, which for JPEG
     * XL and an image decoded from a file means encoding it and keeping it, as {@link #network()} does; otherwise its
     * pixels encoded in the format, a PNG file at the encoder's defaults.
     *
     * @param format {@link ImageFormat#PNG} or {@link ImageFormat#JXL}
     * @param out the stream written; not closed
     * @throws IllegalArgumentException if the format is neither
     * @throws MediaException.Io if writing the stream fails
     */
    public void write(ImageFormat format, OutputStream out) {
        Encoded network = format == ImageFormat.JXL ? network() : this.network;
        if (network != null && network.format() == format) {
            ByteBuf file = network.bytes();
            try {
                file.readBytes(out, file.readableBytes());
            } catch (IOException e) {
                throw new MediaException.Io("Cannot write the image", e);
            }
            return;
        }
        try (MediaSink sink = MediaSink.of(out)) {
            MemorySegment pixels = MemorySegment.ofBuffer(this.pixels);
            switch (format) {
                case PNG -> PngEncoder.encode(pixels, this.width, this.height, this.alpha, PngEncoderOptions.defaults(), sink);
                case JXL -> JxlEncoder.encode(pixels, this.width, this.height, this.alpha, NETWORK_ENCODING, sink);
                default -> throw new IllegalArgumentException(NOT_PNG_OR_JXL);
            }
        }
    }

    /**
     * Images are equal when they have the same size and pixels, however they were read.
     */
    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof AnimationImage other && this.width == other.width && this.height == other.height
                && this.pixels.equals(other.pixels);
    }

    @Override
    public int hashCode() {
        return 31 * (31 * this.width + this.height) + this.pixels.hashCode();
    }

    /**
     * Gives the decoder direct memory once the image size is known. The decoder's limits, at most
     * {@link MediaLimits#DEFAULT}'s pixels, keep its size within an int.
     */
    private static final class Allocation implements PixelTarget {
        private ByteBuffer pixels;

        @Override
        public MemorySegment pixels(int width, int height) {
            this.pixels = ByteBuffer.allocateDirect(width * height * 4);
            return MemorySegment.ofBuffer(this.pixels);
        }
    }
}
