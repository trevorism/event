package com.trevorism.controller

import com.trevorism.model.EventTopic
import com.trevorism.service.TopicService
import io.micronaut.http.HttpStatus
import io.micronaut.http.exceptions.HttpStatusException
import org.junit.jupiter.api.Test

class TopicControllerTest {

    @Test
    void testCreateTopic(){
        TopicController topicController = new TopicController()
        topicController.topicService = service(createTopic: {String topic -> true})
        assert topicController.createTopic(new EventTopic(name: "test")).name == "test"
    }

    @Test
    void testCreateTopicFailing(){
        TopicController topicController = new TopicController()
        topicController.topicService = service(createTopic: {String topic -> false})
        try{
            topicController.createTopic(new EventTopic(name: "test"))
            assert false
        }catch (HttpStatusException e){
            assert HttpStatus.BAD_REQUEST == e.status
        }
    }

    @Test
    void testListTopics(){
        TopicController topicController = new TopicController()
        topicController.topicService = service(getAllTopics: {-> ["alpha", "beta"]})
        assert topicController.listTopics() == ["alpha", "beta"]
    }

    @Test
    void testListTopicsFailureIsBadRequest(){
        TopicController topicController = new TopicController()
        topicController.topicService = service(getAllTopics: {-> throw new IllegalStateException("pubsub down")})
        try{
            topicController.listTopics()
            assert false
        }catch (HttpStatusException e){
            assert HttpStatus.BAD_REQUEST == e.status
        }
    }

    @Test
    void testGetTopicDetails(){
        TopicController topicController = new TopicController()
        topicController.topicService = service(getTopic: {String topic -> "projects/trevorism-data/topics/${topic}".toString()})
        assert topicController.getTopicDetails("alpha") == "projects/trevorism-data/topics/alpha"
    }

    @Test
    void testGetTopicDetailsFailureIsNotFound(){
        TopicController topicController = new TopicController()
        topicController.topicService = service(getTopic: {String topic -> throw new IllegalStateException("missing")})
        try{
            topicController.getTopicDetails("alpha")
            assert false
        }catch (HttpStatusException e){
            assert HttpStatus.NOT_FOUND == e.status
        }
    }

    @Test
    void testDeleteTopic(){
        String deleted = null
        TopicController topicController = new TopicController()
        topicController.topicService = service(deleteTopic: {String topic -> deleted = topic; true})
        assert topicController.delete("alpha").name == "alpha"
        assert deleted == "alpha"
    }

    @Test
    void testDeleteTopicFailureIsNotFound(){
        TopicController topicController = new TopicController()
        topicController.topicService = service(deleteTopic: {String topic -> false})
        try{
            topicController.delete("alpha")
            assert false
        }catch (HttpStatusException e){
            assert HttpStatus.NOT_FOUND == e.status
        }
    }

    private static TopicService service(Map overrides) {
        Map base = [
                createTopic : { String topic -> false },
                getAllTopics: { -> [] },
                getTopic    : { String topic -> null },
                deleteTopic : { String topic -> false }
        ]
        return (base + overrides) as TopicService
    }
}
