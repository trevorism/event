package com.trevorism.controller

import com.trevorism.model.EventSubscription
import com.trevorism.service.SubscriptionService
import io.micronaut.http.HttpStatus
import io.micronaut.http.exceptions.HttpStatusException
import org.junit.jupiter.api.Test

class SubscriptionControllerTest {

    @Test
    void testListSubscriptions(){
        SubscriptionController subscriptionController = new SubscriptionController()
        subscriptionController.subscriptionService = [getAllSubscriptions: {-> [new EventSubscription()]} ] as SubscriptionService
        def subscriptions = subscriptionController.listAllSubscriptions()
        assert subscriptions
        assert subscriptions.size() == 1
    }

    @Test
    void testCreateSubscription(){
        SubscriptionController subscriptionController = new SubscriptionController()
        subscriptionController.subscriptionService = [create: {subscription -> subscription} ] as SubscriptionService
        def subscription = subscriptionController.createSubscription(new EventSubscription())
        assert subscription
    }

    @Test
    void testGetSubscription(){
        SubscriptionController subscriptionController = new SubscriptionController()
        subscriptionController.subscriptionService = [getSubscription: {id -> new EventSubscription()} ] as SubscriptionService
        def subscription = subscriptionController.get("123-234-345")
        assert subscription
    }

    @Test
    void testDelete(){
        SubscriptionController subscriptionController = new SubscriptionController()
        subscriptionController.subscriptionService = [getSubscription: {id -> new EventSubscription()}, delete: {id -> true} ] as SubscriptionService
        def result = subscriptionController.delete("123-234-345")
        assert result
    }

    @Test
    void testListSubscriptionsFailureIsBadRequest(){
        SubscriptionController subscriptionController = new SubscriptionController()
        subscriptionController.subscriptionService = [getAllSubscriptions: {-> throw new IllegalStateException("pubsub down")}] as SubscriptionService
        try{
            subscriptionController.listAllSubscriptions()
            assert false
        }catch (HttpStatusException e){
            assert HttpStatus.BAD_REQUEST == e.status
        }
    }

    @Test
    void testCreateSubscriptionFailureIsBadRequest(){
        SubscriptionController subscriptionController = new SubscriptionController()
        subscriptionController.subscriptionService = [create: {subscription -> throw new IllegalStateException("invalid endpoint")}] as SubscriptionService
        try{
            subscriptionController.createSubscription(new EventSubscription(topic: "alpha"))
            assert false
        }catch (HttpStatusException e){
            assert HttpStatus.BAD_REQUEST == e.status
            assert e.message.contains("alpha")
        }
    }

    @Test
    void testGetMissingSubscriptionIsNotFound(){
        SubscriptionController subscriptionController = new SubscriptionController()
        subscriptionController.subscriptionService = [getSubscription: {id -> throw new IllegalStateException("missing")}] as SubscriptionService
        try{
            subscriptionController.get("123-234-345")
            assert false
        }catch (HttpStatusException e){
            assert HttpStatus.NOT_FOUND == e.status
        }
    }

    @Test
    void testDeleteFailureIsNotFound(){
        SubscriptionController subscriptionController = new SubscriptionController()
        subscriptionController.subscriptionService = [getSubscription: {id -> new EventSubscription()}, delete: {id -> false}] as SubscriptionService
        try{
            subscriptionController.delete("123-234-345")
            assert false
        }catch (HttpStatusException e){
            assert HttpStatus.NOT_FOUND == e.status
        }
    }
}
