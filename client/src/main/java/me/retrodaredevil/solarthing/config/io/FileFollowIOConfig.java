package me.retrodaredevil.solarthing.config.io;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonTypeName;
import me.retrodaredevil.io.IOBundle;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;

/**
 * An {@link IOConfig} implementation that should only be used for debugging or test purposes.
 * <p>
 * Given an input and output path, this implementation produces an {@link IOBundle} relating to those paths.
 * The input file is "followed" and data returned from it is data that is appended to the file only after the {@link IOBundle} has been created.
 * The output file is appended to normally.
 * <p>
 * This implementation has known issues:
 * <ul>
 *     <li>Reads poll for appends at the end of the file.</li>
 *     <li>A detected truncation causes an {@link IOException}. Rapid truncation and regrowth can go undetected.</li>
 * </ul>
 */
@JsonTypeName("file-follow")
@NullMarked
public class FileFollowIOConfig implements IOConfig {
	private final Path input;
	private final @Nullable Path output;

	@JsonCreator
	public FileFollowIOConfig(
			@JsonProperty(value = "input", required = true) Path input,
			@JsonProperty("output") @Nullable Path output
	) {
		this.input = input;
		this.output = output;
	}

	@Override
	public IOBundle createIOBundle() throws IOException {
		SeekableByteChannel channel = Files.newByteChannel(input);
		try {
			long initialSize = channel.size();
			channel.position(initialSize);

			OutputStream outputStream = output == null
					? OutputStream.nullOutputStream()
					: Files.newOutputStream(output, StandardOpenOption.CREATE, StandardOpenOption.APPEND);

			return IOBundle.ofWithClose(
					new FollowingInputStream(channel, initialSize),
					outputStream
			);
		} catch (Exception e) {
			try (channel) {
				throw e;
			}
		}
	}

	private static final class FollowingInputStream extends InputStream {
		private static final Duration POLL_INTERVAL = Duration.ofMillis(200);

		private final SeekableByteChannel channel;
		private final byte[] singleByte = new byte[1];
		private long lastObservedSize;

		private FollowingInputStream(SeekableByteChannel channel, long initialSize) {
			this.channel = channel;
			this.lastObservedSize = initialSize;
		}

		@Override
		public int read() throws IOException {
			int bytesRead = read(singleByte, 0, 1);
			if (bytesRead != 1) {
				throw new AssertionError("Unexpected bytesRead value: " + bytesRead);
			}
			return Byte.toUnsignedInt(singleByte[0]);
		}

		@Override
		public int read(byte[] bytes, int offset, int length) throws IOException {
			ByteBuffer buffer = ByteBuffer.wrap(bytes, offset, length);
			if (length == 0) {
				return 0;
			}
			while (true) {
				checkRemainingBytes();
				int count = channel.read(buffer);
				if (count > 0) {
					return count;
				}
				try {
					Thread.sleep(POLL_INTERVAL);
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
					throw new InterruptedIOException("Interrupted while waiting for file appends");
				}
			}
		}

		@Override
		public int available() throws IOException {
			return (int) Math.min(checkRemainingBytes(), Integer.MAX_VALUE);
		}

		private long checkRemainingBytes() throws IOException {
			long position = channel.position();
			long size = channel.size();
			if (size < Math.max(position, lastObservedSize)) {
				throw new IOException("Input file was truncated while following it");
			}
			lastObservedSize = size;
			return size - position;
		}

		@Override
		public void close() throws IOException {
			channel.close();
		}
	}
}
