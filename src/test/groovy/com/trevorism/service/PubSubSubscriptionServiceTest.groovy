package com.trevorism.service

import com.google.api.gax.rpc.AlreadyExistsException
import com.google.api.gax.rpc.StatusCode
import com.google.iam.v1.Binding
import com.google.iam.v1.GetIamPolicyRequest
import com.google.iam.v1.Policy
import com.google.iam.v1.SetIamPolicyRequest
import com.google.pubsub.v1.ListSubscriptionsRequest
import com.google.pubsub.v1.PushConfig
import com.google.pubsub.v1.Subscription
import com.trevorism.model.EventSubscription
import org.junit.jupiter.api.Test

class PubSubSubscriptionServiceTest {

    private static final String SUBSCRIPTION_PATH = "projects/trevorism-data/subscriptions/"
    private static final String TOPIC_PATH = "projects/trevorism-data/topics/"
    private static final String PUBSUB_SERVICE_ACCOUNT = "serviceAccount:service-381816155418@gcp-sa-pubsub.iam.gserviceaccount.com"

    @Test
    void testCreateSetsFullyQualifiedSubscriptionAndTopicNames() {
        Subscription requested = null
        PubSubSubscriptionService service = service(createSubscription: { Subscription s -> requested = s; s })

        service.create(subscriptionRequest())

        assert requested.name == "${SUBSCRIPTION_PATH}mySub"
        assert requested.topic == "${TOPIC_PATH}myTopic"
    }

    @Test
    void testCreateUsesNoWrapperPushConfigThatWritesMetadata() {
        Subscription requested = null
        PubSubSubscriptionService service = service(createSubscription: { Subscription s -> requested = s; s })

        service.create(subscriptionRequest())

        PushConfig pushConfig = requested.pushConfig
        assert pushConfig.pushEndpoint == "https://example.com/hook"
        assert pushConfig.hasNoWrapper()
        assert !pushConfig.hasPubsubWrapper()
        assert pushConfig.noWrapper.writeMetadata
    }

    @Test
    void testCreatePassesThroughRequestedAckDeadline() {
        Subscription requested = null
        PubSubSubscriptionService service = service(createSubscription: { Subscription s -> requested = s; s })

        service.create(subscriptionRequest(ackDeadlineSeconds: 45))

        assert requested.ackDeadlineSeconds == 45
    }

    @Test
    void testCreateSetsDeadLetterPolicyWithFiveDeliveryAttempts() {
        Subscription requested = null
        PubSubSubscriptionService service = service(createSubscription: { Subscription s -> requested = s; s })

        service.create(subscriptionRequest())

        assert requested.hasDeadLetterPolicy()
        assert requested.deadLetterPolicy.deadLetterTopic == "${TOPIC_PATH}dead-letter-topic"
        assert requested.deadLetterPolicy.maxDeliveryAttempts == 5
        assert PubSubSubscriptionService.MAX_DELIVERY_ATTEMPTS == 5
    }

    @Test
    void testCreateSetsNonExpiringExpirationPolicy() {
        Subscription requested = null
        PubSubSubscriptionService service = service(createSubscription: { Subscription s -> requested = s; s })

        service.create(subscriptionRequest())

        assert requested.hasExpirationPolicy()
        assert !requested.expirationPolicy.hasTtl()
    }

    @Test
    void testCreateGrantsSubscriberRoleToThePubSubServiceAccount() {
        SetIamPolicyRequest applied = null
        PubSubSubscriptionService service = service(
                createSubscription: { Subscription s -> s },
                setIamPolicy: { SetIamPolicyRequest request -> applied = request; request.policy })

        service.create(subscriptionRequest())

        assert applied.resource == "${SUBSCRIPTION_PATH}mySub"
        Binding binding = applied.policy.bindingsList.find { it.role == "roles/pubsub.subscriber" }
        assert binding
        assert binding.membersList == [PUBSUB_SERVICE_ACCOUNT]
    }

    @Test
    void testCreateReadsThePolicyOfTheNewSubscriptionAndKeepsExistingBindings() {
        String policyResourceRead = null
        SetIamPolicyRequest applied = null
        Binding preexisting = Binding.newBuilder().setRole("roles/pubsub.viewer").addMembers("user:someone@example.com").build()
        PubSubSubscriptionService service = service(
                createSubscription: { Subscription s -> s },
                getIamPolicy: { GetIamPolicyRequest request ->
                    policyResourceRead = request.resource
                    Policy.newBuilder().addBindings(preexisting).build()
                },
                setIamPolicy: { SetIamPolicyRequest request -> applied = request; request.policy })

        service.create(subscriptionRequest())

        assert policyResourceRead == "${SUBSCRIPTION_PATH}mySub"
        assert applied.policy.bindingsList.size() == 2
        assert applied.policy.bindingsList.contains(preexisting)
    }

    @Test
    void testCreateSucceedsEvenWhenTheIamBindingFails() {
        PubSubSubscriptionService service = service(
                createSubscription: { Subscription s -> s },
                getIamPolicy: { GetIamPolicyRequest request -> throw new IllegalStateException("no iam permission") })

        EventSubscription created = service.create(subscriptionRequest())

        assert created.name == "mySub"
        assert created.url == "https://example.com/hook"
    }

    @Test
    void testCreateOnAnExistingSubscriptionReturnsTheExistingOne() {
        boolean iamTouched = false
        Subscription existing = subscription("mySub", "myTopic", "https://old.example.com/hook", 30)
        PubSubSubscriptionService service = service(
                createSubscription: { Subscription s -> throw alreadyExists() },
                getSubscription: { String name -> existing },
                getIamPolicy: { GetIamPolicyRequest request -> iamTouched = true; Policy.newBuilder().build() })

        EventSubscription result = service.create(subscriptionRequest())

        assert result.name == "mySub"
        assert result.url == "https://old.example.com/hook"
        assert result.ackDeadlineSeconds == 30
        assert !iamTouched
    }

    @Test
    void testCreateOnAnExistingSubscriptionWithTheSameEndpointIsStillReturned() {
        Subscription existing = subscription("mySub", "myTopic", "https://example.com/hook", 60)
        PubSubSubscriptionService service = service(
                createSubscription: { Subscription s -> throw alreadyExists() },
                getSubscription: { String name -> existing })

        assert service.create(subscriptionRequest()).url == "https://example.com/hook"
    }

    @Test
    void testGetSubscriptionLooksUpTheFullyQualifiedName() {
        String requestedName = null
        PubSubSubscriptionService service = service(getSubscription: { String name ->
            requestedName = name
            subscription("mySub", "myTopic", "https://example.com/hook", 60)
        })

        service.getSubscription("mySub")

        assert requestedName == "${SUBSCRIPTION_PATH}mySub"
    }

    @Test
    void testGetSubscriptionStripsTheProjectPrefixesFromNameAndTopic() {
        PubSubSubscriptionService service = service(getSubscription: { String name ->
            subscription("mySub", "myTopic", "https://example.com/hook", 90)
        })

        EventSubscription subscriber = service.getSubscription("mySub")

        assert subscriber.name == "mySub"
        assert subscriber.topic == "myTopic"
        assert subscriber.url == "https://example.com/hook"
        assert subscriber.ackDeadlineSeconds == 90
    }

    @Test
    void testGetSubscriptionReturnsNullWhenMissing() {
        PubSubSubscriptionService service = service(getSubscription: { String name -> null })

        assert service.getSubscription("missing") == null
    }

    @Test
    void testGetAllSubscriptionsListsTheProject() {
        ListSubscriptionsRequest listRequest = null
        PubSubSubscriptionService service = service(listSubscriptions: { ListSubscriptionsRequest request ->
            listRequest = request
            []
        })

        service.getAllSubscriptions()

        assert listRequest.project == "projects/trevorism-data"
    }

    @Test
    void testGetAllSubscriptionsStripsThePrefixOfEveryEntry() {
        PubSubSubscriptionService service = service(listSubscriptions: { ListSubscriptionsRequest request ->
            [subscription("first", "alpha", "https://example.com/first", 10),
             subscription("second", "beta", "https://example.com/second", 20)]
        })

        List<EventSubscription> subscribers = service.getAllSubscriptions()

        assert subscribers*.name == ["first", "second"]
        assert subscribers*.topic == ["alpha", "beta"]
        assert subscribers*.ackDeadlineSeconds == [10, 20]
    }

    @Test
    void testDeleteUsesTheFullyQualifiedName() {
        String deletedName = null
        PubSubSubscriptionService service = service(deleteSubscription: { String name -> deletedName = name })

        assert service.delete("mySub")
        assert deletedName == "${SUBSCRIPTION_PATH}mySub"
    }

    @Test
    void testDeleteReturnsFalseWhenPubSubRejectsIt() {
        PubSubSubscriptionService service = service(deleteSubscription: { String name ->
            throw new IllegalStateException("not found")
        })

        assert !service.delete("mySub")
    }

    private static PubSubSubscriptionService service(Map overrides) {
        return new PubSubSubscriptionService(gateway(overrides))
    }

    private static SubscriptionAdminGateway gateway(Map overrides) {
        Map base = [
                listSubscriptions : { ListSubscriptionsRequest request -> [] },
                getSubscription   : { String name -> null },
                createSubscription: { Subscription subscription -> subscription },
                deleteSubscription: { String name -> },
                getIamPolicy      : { GetIamPolicyRequest request -> Policy.newBuilder().build() },
                setIamPolicy      : { SetIamPolicyRequest request -> request.policy }
        ]
        return (base + overrides) as SubscriptionAdminGateway
    }

    private static EventSubscription subscriptionRequest(Map overrides = [:]) {
        Map values = [name: "mySub", topic: "myTopic", url: "https://example.com/hook"] + overrides
        return new EventSubscription(values)
    }

    private static Subscription subscription(String name, String topic, String url, int ackDeadlineSeconds) {
        return Subscription.newBuilder()
                .setName("${SUBSCRIPTION_PATH}${name}")
                .setTopic("${TOPIC_PATH}${topic}")
                .setPushConfig(PushConfig.newBuilder().setPushEndpoint(url).build())
                .setAckDeadlineSeconds(ackDeadlineSeconds)
                .build()
    }

    private static AlreadyExistsException alreadyExists() {
        StatusCode statusCode = [
                getCode         : { StatusCode.Code.ALREADY_EXISTS },
                getTransportCode: { null }
        ] as StatusCode
        return new AlreadyExistsException(new RuntimeException("already exists"), statusCode, false)
    }
}
