package com.trevorism.service

import com.google.cloud.pubsub.v1.TopicAdminClient
import com.google.pubsub.v1.ListTopicsRequest
import com.google.pubsub.v1.Topic
import com.google.pubsub.v1.TopicName
import groovy.transform.TypeChecked

@TypeChecked
@jakarta.inject.Singleton
class PubSubTopicAdminGateway implements TopicAdminGateway {

    private TopicAdminClient topicAdminClient = TopicAdminClient.create()

    @Override
    Topic createTopic(TopicName topicName) {
        return topicAdminClient.createTopic(topicName)
    }

    @Override
    Iterable<Topic> listTopics(ListTopicsRequest listTopicsRequest) {
        return topicAdminClient.listTopics(listTopicsRequest).iterateAll()
    }

    @Override
    Topic getTopic(String topicName) {
        return topicAdminClient.getTopic(topicName)
    }

    @Override
    void deleteTopic(String topicName) {
        topicAdminClient.deleteTopic(topicName)
    }
}
