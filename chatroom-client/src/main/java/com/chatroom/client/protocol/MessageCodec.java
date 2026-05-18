package com.chatroom.client.protocol;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

public class MessageCodec {

    public static final int LENGTH_FIELD_SIZE = 4;
    public static final int HEADER_SIZE = MessageHeader.HEADER_LENGTH;

    public static ByteBuffer encode(MessageHeader header, byte[] body) {
        int bodyLen = (body != null) ? body.length : 0;
        header.setBodyLen(bodyLen);
        header.setTimestamp(System.currentTimeMillis());

        ByteBuffer headerBuf = MessageHeader.encode(header);
        int totalLen = LENGTH_FIELD_SIZE + HEADER_SIZE + bodyLen;

        ByteBuffer result = ByteBuffer.allocate(totalLen);
        result.order(ByteOrder.BIG_ENDIAN);
        result.putInt(HEADER_SIZE + bodyLen);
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

            if (totalLen < HEADER_SIZE || totalLen > 65536 + HEADER_SIZE) {
                buffer.clear();
                return messages;
            }

            if (buffer.remaining() < totalLen) {
                buffer.reset();
                break;
            }

            MessageHeader header = MessageHeader.decode(buffer);
            if (header == null) {
                buffer.reset();
                break;
            }

            int bodyLen = header.getBodyLen();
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
