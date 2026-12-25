package com.trevorism.service

import com.google.pubsub.v1.ListTopicsRequest
import com.google.pubsub.v1.Topic
import com.google.pubsub.v1.TopicName
import org.junit.jupiter.api.Test

class PubSubTopicServiceTest {

    private static final String TOPIC_PATH = "projects/trevorism-data/topics/"

    @Test
    void testCreateTopicQualifiesTheTopicWithTheProject() {
        TopicName created = null
        PubSubTopicService service = service(createTopic: { TopicName topicName ->
            created = topicName
            topic("myTopic")
        })

        assert service.createTopic("myTopic")
        assert created.project == "trevorism-data"
        assert created.topic == "myTopic"
        assert created.toString() == "${TOPIC_PATH}myTopic"
    }

    @Test
    void testCreateTopicReturnsFalseWhenPubSubRejectsIt() {
        PubSubTopicService service = service(createTopic: { TopicName topicName ->
            throw new IllegalStateException("topic exists")
        })

        assert !service.createTopic("myTopic")
    }

    @Test
    void testGetAllTopicsListsTheProject() {
        ListTopicsRequest listRequest = null
        PubSubTopicService service = service(listTopics: { ListTopicsRequest request -> listRequest = request; [] })

        service.getAllTopics()

        assert listRequest.project == "projects/trevorism-data"
    }

    @Test
    void testGetAllTopicsStripsTheProjectPrefix() {
        PubSubTopicService service = service(listTopics: { ListTopicsRequest request ->
            [topic("alpha"), topic("beta")]
        })

        assert service.getAllTopics() == ["alpha", "beta"]
    }

    @Test
    void testGetTopicLooksUpTheFullyQualifiedName() {
        String requested = null
        PubSubTopicService service = service(getTopic: { String name -> requested = name; topic("myTopic") })

        assert service.getTopic("myTopic") == "${TOPIC_PATH}myTopic"
        assert requested == "${TOPIC_PATH}myTopic"
    }

    @Test
    void testGetTopicReturnsNullWhenMissing() {
        PubSubTopicService service = service(getTopic: { String name -> null })

        assert service.getTopic("myTopic") == null
    }

    @Test
    void testDeleteTopicUsesTheFullyQualifiedName() {
        String deleted = null
        PubSubTopicService service = service(deleteTopic: { String name -> deleted = name })

        assert service.deleteTopic("myTopic")
        assert deleted == "${TOPIC_PATH}myTopic"
    }

    @Test
    void testDeleteTopicReturnsFalseWhenPubSubRejectsIt() {
        PubSubTopicService service = service(deleteTopic: { String name ->
            throw new IllegalStateException("not found")
        })

        assert !service.deleteTopic("myTopic")
    }

    private static PubSubTopicService service(Map overrides) {
        Map base = [
                createTopic: { TopicName topicName -> topic(topicName.topic) },
                listTopics : { ListTopicsRequest request -> [] },
                getTopic   : { String name -> null },
                deleteTopic: { String name -> }
        ]
        return new PubSubTopicService((base + overrides) as TopicAdminGateway)
    }

    private static Topic topic(String name) {
        return Topic.newBuilder().setName("${TOPIC_PATH}${name}").build()
    }
}
