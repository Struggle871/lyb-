package com.chatroom.protocol;

import com.chatroom.common.Constants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

public class MessageCodec {
    private static final Logger logger = LoggerFactory.getLogger(MessageCodec.class);

    public static final int LENGTH_FIELD_SIZE = Constants.LENGTH_FIELD_SIZE;
    public static final int HEADER_SIZE = Constants.HEADER_LENGTH;

    public static ByteBuffer encode(MessageHeader header, byte[] body) {
        int bodyLen = (body != null) ? body.length : 0;
        header.setBodyLen(bodyLen);
        header.setTimestamp(System.currentTimeMillis());

        ByteBuffer headerBuf = MessageHeader.encode(header);
        int totalLen = LENGTH_FIELD_SIZE + Constants.HEADER_LENGTH + bodyLen;

        ByteBuffer result = ByteBuffer.allocate(totalLen);
        result.order(ByteOrder.BIG_ENDIAN);
        result.putInt(Constants.HEADER_LENGTH + bodyLen);
        result.put(headerBuf);
        if (body != null && body.length > 0) {
            result.put(body);
        }
        result.flip();
        return result;
    }

    public static List<DecodedMessage> decode(ByteBuffer buffer) {
        buffer.order(ByteOrder.BIG_ENDIAN);
        List<DecodedMessage> messages = new ArrayList<>();

        while (buffer.remaining() >= LENGTH_FIELD_SIZE) {
            buffer.mark();
            int totalLen = buffer.getInt();

            if (totalLen < HEADER_SIZE || totalLen > Constants.MAX_BODY_LENGTH + HEADER_SIZE) {
                logger.warn("Invalid packet length: {}, discarding buffer", totalLen);
                buffer.clear();
                return messages;
            }

            if (buffer.remaining() < totalLen) {
                buffer.reset();
                break;
            }

            MessageHeader header = MessageHeader.decode(buffer);
            if (header == null) {
                logger.warn("Failed to decode header");
                buffer.reset();
                break;
            }

            if (header.getMagic() != Constants.MAGIC_NUMBER) {
                logger.warn("Magic mismatch: expected={}, got={}", Constants.MAGIC_NUMBER, header.getMagic());
                buffer.clear();
                return messages;
            }

            if (header.getVersion() != Constants.PROTOCOL_VERSION) {
                logger.warn("Version mismatch: expected={}, got={}", Constants.PROTOCOL_VERSION, header.getVersion());
                buffer.clear();
                return messages;
            }

            int bodyLen = header.getBodyLen();
            if (bodyLen < 0 || bodyLen > Constants.MAX_BODY_LENGTH) {
                logger.warn("Invalid body length: {}", bodyLen);
                buffer.clear();
                return messages;
            }

            byte[] body = null;
            if (bodyLen > 0) {
                body = new byte[bodyLen];
                buffer.get(body);
            }

            messages.add(new DecodedMessage(header, body));
        }

        if (buffer.position() > 0 && buffer.hasRemaining()) {
            ByteBuffer compacted = ByteBuffer.allocate(buffer.remaining());
            compacted.put(buffer);
            compacted.flip();
            buffer.clear();
            buffer.put(compacted);
            buffer.flip();
        }

        return messages;
    }

    public static class DecodedMessage {
        private final MessageHeader header;
        private final byte[] body;

        public DecodedMessage(MessageHeader header, byte[] body) {
            this.header = header;
            this.body = body;
        }

        public MessageHeader getHeader() { return header; }
        public byte[] getBody() { return body; }
    }
}
