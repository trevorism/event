package com.trevorism.service

import com.google.pubsub.v1.ListTopicsRequest
import com.google.pubsub.v1.Topic
import com.google.pubsub.v1.TopicName

interface TopicAdminGateway {

    Topic createTopic(TopicName topicName)

    Iterable<Topic> listTopics(ListTopicsRequest listTopicsRequest)

    Topic getTopic(String topicName)

    void deleteTopic(String topicName)
}
