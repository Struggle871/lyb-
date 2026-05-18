package com.chatroom.protocol;

import com.chatroom.common.Constants;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MessageCodecTest {

    @Test
    void testEncodeDecodeSinglePacket() {
        MessageHeader header = new MessageHeader();
        header.setMsgType(MessageType.MSG_DANMAKU.getCode());
        header.setRoomId(100);
        header.setUserId(200);

        byte[] body = "hello world".getBytes();
        ByteBuffer packet = MessageCodec.encode(header, body);

        List<MessageCodec.DecodedMessage> messages = MessageCodec.decode(packet);
        assertEquals(1, messages.size());

        MessageCodec.DecodedMessage decoded = messages.get(0);
        MessageHeader decodedHeader = decoded.getHeader();

        assertEquals(Constants.MAGIC_NUMBER, decodedHeader.getMagic());
        assertEquals(Constants.PROTOCOL_VERSION, decodedHeader.getVersion());
        assertEquals(MessageType.MSG_DANMAKU.getCode(), decodedHeader.getMsgType());
        assertEquals(100, decodedHeader.getRoomId());
        assertEquals(200, decodedHeader.getUserId());
        assertEquals(body.length, decodedHeader.getBodyLen());

        assertArrayEquals(body, decoded.getBody());
    }

    @Test
    void testStickyPacket() {
        MessageHeader header1 = new MessageHeader();
        header1.setMsgType(MessageType.MSG_DANMAKU.getCode());
        byte[] body1 = "first".getBytes();
        ByteBuffer packet1 = MessageCodec.encode(header1, body1);

        MessageHeader header2 = new MessageHeader();
        header2.setMsgType(MessageType.MSG_GIFT.getCode());
        byte[] body2 = "second".getBytes();
        ByteBuffer packet2 = MessageCodec.encode(header2, body2);

        ByteBuffer combined = ByteBuffer.allocate(packet1.remaining() + packet2.remaining());
        combined.put(packet1);
        combined.put(packet2);
        combined.flip();

        List<MessageCodec.DecodedMessage> messages = MessageCodec.decode(combined);
        assertEquals(2, messages.size());
        assertEquals(MessageType.MSG_DANMAKU.getCode(), messages.get(0).getHeader().getMsgType());
        assertEquals(MessageType.MSG_GIFT.getCode(), messages.get(1).getHeader().getMsgType());
    }

    @Test
    void testHalfPacket() {
        MessageHeader header = new MessageHeader();
        header.setMsgType(MessageType.MSG_DANMAKU.getCode());
        byte[] body = "half packet test".getBytes();
        ByteBuffer packet = MessageCodec.encode(header, body);

        int halfSize = packet.remaining() / 2;
        byte[] firstHalf = new byte[halfSize];
        packet.get(firstHalf);

        ByteBuffer partial = ByteBuffer.wrap(firstHalf);
        List<MessageCodec.DecodedMessage> messages = MessageCodec.decode(partial);
        assertTrue(messages.isEmpty());
    }

    @Test
    void testInvalidMagic() {
        ByteBuffer buf = ByteBuffer.allocate(52);
        buf.order(java.nio.ByteOrder.BIG_ENDIAN);
        buf.putInt(48);
        buf.putInt(0xDEAD);
        buf.putShort((short) 1);
        buf.putShort((short) 48);
        buf.putShort((short) MessageType.MSG_DANMAKU.getCode());
        buf.putShort((short) 0);
        buf.putLong(0);
        buf.putLong(0);
        buf.putLong(0);
        buf.putLong(0);
        buf.putInt(0);
        buf.flip();

        List<MessageCodec.DecodedMessage> messages = MessageCodec.decode(buf);
        assertTrue(messages.isEmpty());
    }

    @Test
    void testInvalidLength() {
        ByteBuffer buf = ByteBuffer.allocate(4);
        buf.order(java.nio.ByteOrder.BIG_ENDIAN);
        buf.putInt(Integer.MAX_VALUE);
        buf.flip();

        List<MessageCodec.DecodedMessage> messages = MessageCodec.decode(buf);
        assertTrue(messages.isEmpty());
    }
}
