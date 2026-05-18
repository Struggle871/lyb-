package com.chatroom.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RoomServiceTest {

    @Test
    void testValidStateTransitionCreatedToReady() {
        RoomService service = createService();
        assertTrue(service.isValidStateTransition(RoomService.RoomState.CREATED, RoomService.RoomState.READY));
    }

    @Test
    void testValidStateTransitionReadyToLive() {
        RoomService service = createService();
        assertTrue(service.isValidStateTransition(RoomService.RoomState.READY, RoomService.RoomState.LIVE));
    }

    @Test
    void testValidStateTransitionLiveToOffline() {
        RoomService service = createService();
        assertTrue(service.isValidStateTransition(RoomService.RoomState.LIVE, RoomService.RoomState.OFFLINE));
    }

    @Test
    void testValidStateTransitionOfflineToClosed() {
        RoomService service = createService();
        assertTrue(service.isValidStateTransition(RoomService.RoomState.OFFLINE, RoomService.RoomState.CLOSED));
    }

    @Test
    void testInvalidStateTransitionCreatedToLive() {
        RoomService service = createService();
        assertFalse(service.isValidStateTransition(RoomService.RoomState.CREATED, RoomService.RoomState.LIVE));
    }

    @Test
    void testInvalidStateTransitionLiveToCreated() {
        RoomService service = createService();
        assertFalse(service.isValidStateTransition(RoomService.RoomState.LIVE, RoomService.RoomState.CREATED));
    }

    @Test
    void testInvalidStateTransitionClosedToAny() {
        RoomService service = createService();
        assertFalse(service.isValidStateTransition(RoomService.RoomState.CLOSED, RoomService.RoomState.LIVE));
        assertFalse(service.isValidStateTransition(RoomService.RoomState.CLOSED, RoomService.RoomState.CREATED));
    }

    private RoomService createService() {
        return new RoomService(null, null, null, null, null);
    }
}
