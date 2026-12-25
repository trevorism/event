package com.trevorism.service

import com.google.api.gax.rpc.AlreadyExistsException
import com.google.iam.v1.Binding
import com.google.iam.v1.GetIamPolicyRequest
import com.google.iam.v1.Policy
import com.google.iam.v1.SetIamPolicyRequest
import com.google.protobuf.Duration
import com.google.pubsub.v1.*
import com.trevorism.model.EventSubscription
import groovy.transform.TypeChecked
import org.slf4j.Logger
import org.slf4j.LoggerFactory

@TypeChecked
@jakarta.inject.Singleton
class PubSubSubscriptionService implements SubscriptionService {

    public static final GString SUBSCRIPTION_PREFIX = "projects/${EventService.PROJECT_ID}/subscriptions/"
    public static final int MAX_DELIVERY_ATTEMPTS = 5
    private static final Logger log = LoggerFactory.getLogger(PubSubSubscriptionService.class.name)

    private final SubscriptionAdminGateway subscriptionAdminGateway

    PubSubSubscriptionService(SubscriptionAdminGateway subscriptionAdminGateway) {
        this.subscriptionAdminGateway = subscriptionAdminGateway
    }

    @Override
    List<EventSubscription> getAllSubscriptions() {
        ListSubscriptionsRequest listSubscriptionsRequest = ListSubscriptionsRequest.newBuilder().setProject(ProjectName.format(EventService.PROJECT_ID)).build()
        List<EventSubscription> subscribers = []
        for (Subscription subscription : subscriptionAdminGateway.listSubscriptions(listSubscriptionsRequest)) {
            subscribers << createSubscriber(subscription)
        }
        return subscribers
    }

    @Override
    EventSubscription getSubscription(String name) {
        Subscription subscription = subscriptionAdminGateway.getSubscription("$SUBSCRIPTION_PREFIX${name}")
        return createSubscriber(subscription)
    }

    @Override
    EventSubscription create(EventSubscription eventSubscription) {
        TopicName topicName = TopicName.of(EventService.PROJECT_ID, eventSubscription.topic)
        SubscriptionName subscriptionName = SubscriptionName.of(EventService.PROJECT_ID, eventSubscription.name)
        PushConfig.NoWrapper noWrapper = PushConfig.NoWrapper.newBuilder().setWriteMetadata(true).build()
        PushConfig pushConfig = PushConfig.newBuilder().setPushEndpoint(eventSubscription.url).setNoWrapper(noWrapper).build()

        DeadLetterPolicy deadLetterPolicy = DeadLetterPolicy.newBuilder()
                .setDeadLetterTopic("${PubSubTopicService.TOPIC_PREFIX}dead-letter-topic")
                .setMaxDeliveryAttempts(MAX_DELIVERY_ATTEMPTS)
                .build()

        Subscription subscriptionToCreate = Subscription.newBuilder()
                .setName(subscriptionName.toString())
                .setTopic(topicName.toString())
                .setPushConfig(pushConfig)
                .setAckDeadlineSeconds(eventSubscription.ackDeadlineSeconds)
                .setDeadLetterPolicy(deadLetterPolicy)
                .setExpirationPolicy(ExpirationPolicy.getDefaultInstance())
                .build()

        Subscription subscription
        try {
            subscription = subscriptionAdminGateway.createSubscription(subscriptionToCreate)
            assignSubscriberRoleToSubscription(subscriptionName.toString())
        } catch (AlreadyExistsException ignored) {
            subscription = subscriptionAdminGateway.getSubscription(subscriptionName.toString())
            warnOnPushEndpointDrift(eventSubscription, subscription)
        }
        return createSubscriber(subscription)
    }

    private static void warnOnPushEndpointDrift(EventSubscription requested, Subscription existing) {
        String existingUrl = existing.getPushConfig().pushEndpoint
        if (existingUrl != requested.url) {
            log.warn("Subscription ${requested.name} already exists and pushes to ${existingUrl}, not the requested ${requested.url}. Delete and recreate it to change the endpoint.")
        }
    }

    private void assignSubscriberRoleToSubscription(String subscriptionName) {
        try {
            GetIamPolicyRequest request = GetIamPolicyRequest.newBuilder()
                    .setResource(subscriptionName)
                    .build()

            Policy policy = subscriptionAdminGateway.getIamPolicy(request)
            String serviceAccountEmail = "service-381816155418@gcp-sa-pubsub.iam.gserviceaccount.com"
            Binding binding = Binding.newBuilder()
                    .setRole("roles/pubsub.subscriber")
                    .addMembers("serviceAccount:" + serviceAccountEmail)
                    .build()

            Policy updatedPolicy = policy.toBuilder().addBindings(binding).build()
            SetIamPolicyRequest setPolicyRequest = SetIamPolicyRequest.newBuilder()
                    .setResource(subscriptionName)
                    .setPolicy(updatedPolicy)
                    .build()
            subscriptionAdminGateway.setIamPolicy(setPolicyRequest)
        } catch (Exception e) {
            log.warn("Failed to assign subscriber role to subscription", e)
        }
    }

    @Override
    boolean delete(String name) {
        try {
            subscriptionAdminGateway.deleteSubscription("$SUBSCRIPTION_PREFIX${name}")
            return true
        } catch (Exception e) {
            log.warn("Failed to delete subscription: ${name}", e)
            return false
        }
    }

    private static EventSubscription createSubscriber(Subscription subscription) {
        if (!subscription)
            return null

        EventSubscription subscriber = new EventSubscription()
        subscriber.name = subscription.name.substring(SUBSCRIPTION_PREFIX.length())
        subscriber.url = subscription.getPushConfig().pushEndpoint
        subscriber.topic = subscription.topic.substring(PubSubTopicService.TOPIC_PREFIX.length())
        subscriber.ackDeadlineSeconds = subscription.getAckDeadlineSeconds()
        return subscriber
    }
}
