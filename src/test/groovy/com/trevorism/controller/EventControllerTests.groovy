package com.trevorism.controller

import com.trevorism.service.EventService
import io.micronaut.http.HttpStatus
import io.micronaut.http.exceptions.HttpStatusException
import org.junit.jupiter.api.Test

class EventControllerTests {

    @Test
    void testSendEvent(){
        EventController eventController = new EventController()
        eventController.eventService = [sendEvent: {String event, map, request -> event}] as EventService
        assert eventController.sendEvent("test", [x:"y"], null) == [x:"y"]
    }

    @Test
    void testSendEventError(){
        EventController eventController = new EventController()
        eventController.eventService = [sendEvent: {String event, map, request -> throw new IllegalStateException("publish failed")}] as EventService
        try{
            eventController.sendEvent("test", [x:"y"], null)
            assert false
        }catch (HttpStatusException e){
            assert HttpStatus.BAD_REQUEST == e.status
            assert e.message.contains("test")
        }
    }
}
