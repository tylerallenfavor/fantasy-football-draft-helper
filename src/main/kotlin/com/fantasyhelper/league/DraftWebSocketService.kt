package com.fantasyhelper.league

import org.slf4j.LoggerFactory
import org.springframework.messaging.simp.SimpMessagingTemplate
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class DraftWebSocketService(private val messagingTemplate: SimpMessagingTemplate) {

    private val log = LoggerFactory.getLogger(javaClass)

    fun pushRecommendations(draftId: UUID, recommendations: List<RecommendationResponse>) {
        log.debug("Pushing {} recommendations for draft {}", recommendations.size, draftId)
        messagingTemplate.convertAndSend("/topic/draft/$draftId/recommendations", recommendations)
    }
}
