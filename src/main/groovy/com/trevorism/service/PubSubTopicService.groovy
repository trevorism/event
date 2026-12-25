package com.trevorism.service

import com.google.pubsub.v1.ListTopicsRequest
import com.google.pubsub.v1.ProjectName
import com.google.pubsub.v1.Topic
import com.google.pubsub.v1.TopicName
import groovy.transform.TypeChecked
import org.slf4j.Logger
import org.slf4j.LoggerFactory


@TypeChecked
@jakarta.inject.Singleton
class PubSubTopicService implements TopicService {

    public static final String TOPIC_PREFIX = "projects/${EventService.PROJECT_ID}/topics/"
    private static final Logger log = LoggerFactory.getLogger(PubSubTopicService.class.name)

    private final TopicAdminGateway topicAdminGateway

    PubSubTopicService(TopicAdminGateway topicAdminGateway) {
        this.topicAdminGateway = topicAdminGateway
    }

    @Override
    boolean createTopic(String topicId) {
        try {
            TopicName topicName = TopicName.of(EventService.PROJECT_ID, topicId)
            Topic topic = topicAdminGateway.createTopic(topicName)
            return topic
        } catch (Exception e) {
            log.warn("Failed to create topic: ${e.message}")
            return false
        }
    }

    List<String> getAllTopics() {
        ListTopicsRequest listTopicsRequest = ListTopicsRequest.newBuilder().setProject(ProjectName.format(EventService.PROJECT_ID)).build()
        List<String> topics = []
        for (Topic topic : topicAdminGateway.listTopics(listTopicsRequest)) {
            topics << topic.name.substring(TOPIC_PREFIX.length())
        }
        return topics
    }

    String getTopic(String topic) {
        return topicAdminGateway.getTopic("$TOPIC_PREFIX$topic")?.name
    }

    boolean deleteTopic(String topic) {
        try {
            topicAdminGateway.deleteTopic("$TOPIC_PREFIX$topic")
            return true
        } catch (Exception e) {
            log.warn("Failed to delete topic: ${e.message}")
            return false
        }
    }
}
