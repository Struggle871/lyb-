package com.chatroom.model;

import java.time.LocalDateTime;

public class RoomMember {
    private Long id;
    private Long roomId;
    private Long userId;
    private int memberRole;
    private LocalDateTime joinTime;
    private LocalDateTime leaveTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getRoomId() { return roomId; }
    public void setRoomId(Long roomId) { this.roomId = roomId; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public int getMemberRole() { return memberRole; }
    public void setMemberRole(int memberRole) { this.memberRole = memberRole; }

    public LocalDateTime getJoinTime() { return joinTime; }
    public void setJoinTime(LocalDateTime joinTime) { this.joinTime = joinTime; }

    public LocalDateTime getLeaveTime() { return leaveTime; }
    public void setLeaveTime(LocalDateTime leaveTime) { this.leaveTime = leaveTime; }
}
