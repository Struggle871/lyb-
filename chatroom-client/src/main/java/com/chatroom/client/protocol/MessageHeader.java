package com.chatroom.client.protocol;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public class MessageHeader {

    public static final int MAGIC_NUMBER = 0xCAFE;
    public static final short PROTOCOL_VERSION = 1;
    public static final int HEADER_LENGTH = 48;

    private int magic;
    private short version;
    private short headerLen;
    private int msgType;
    private short flags;
    private long seq;
    private long roomId;
    private long userId;
    private long timestamp;
    private int bodyLen;

    public MessageHeader() {
        this.magic = MAGIC_NUMBER;
        this.version = PROTOCOL_VERSION;
        this.headerLen = HEADER_LENGTH;
    }

    public int getMagic() { return magic; }
    public void setMagic(int magic) { this.magic = magic; }
    public short getVersion() { return version; }
    public void setVersion(short version) { this.version = version; }
    public short getHeaderLen() { return headerLen; }
    public void setHeaderLen(short headerLen) { this.headerLen = headerLen; }
    public int getMsgType() { return msgType; }
    public void setMsgType(int msgType) { this.msgType = msgType; }
    public short getFlags() { return flags; }
    public void setFlags(short flags) { this.flags = flags; }
    public long getSeq() { return seq; }
    public void setSeq(long seq) { this.seq = seq; }
    public long getRoomId() { return roomId; }
    public void setRoomId(long roomId) { this.roomId = roomId; }
    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }
    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
    public int getBodyLen() { return bodyLen; }
    public void setBodyLen(int bodyLen) { this.bodyLen = bodyLen; }

    public static ByteBuffer encode(MessageHeader header) {
        ByteBuffer buf = ByteBuffer.allocate(HEADER_LENGTH);
        buf.order(ByteOrder.BIG_ENDIAN);
        buf.putInt(header.magic);
        buf.putShort(header.version);
        buf.putShort(header.headerLen);
        buf.putShort((short) header.msgType);
        buf.putShort(header.flags);
        buf.putLong(header.seq);
        buf.putLong(header.roomId);
        buf.putLong(header.userId);
        buf.putLong(header.timestamp);
        buf.putInt(header.bodyLen);
        buf.flip();
        return buf;
    }

    public static MessageHeader decode(ByteBuffer buf) {
        if (buf.remaining() < HEADER_LENGTH) {
            return null;
        }
        ByteOrder originalOrder = buf.order();
        buf.order(ByteOrder.BIG_ENDIAN);
        MessageHeader header = new MessageHeader();
        header.magic = buf.getInt();
        header.version = buf.getShort();
        header.headerLen = buf.getShort();
        header.msgType = buf.getShort() & 0xFFFF;
        header.flags = buf.getShort();
        header.seq = buf.getLong();
        header.roomId = buf.getLong();
        header.userId = buf.getLong();
        header.timestamp = buf.getLong();
        header.bodyLen = buf.getInt();
        buf.order(originalOrder);
        return header;
    }
}
