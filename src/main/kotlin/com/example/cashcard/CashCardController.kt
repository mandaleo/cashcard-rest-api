package com.example.cashcard

import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Sort
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.util.UriComponentsBuilder
import java.net.URI
import java.security.Principal
import kotlin.jvm.optionals.getOrNull

@RestController
@RequestMapping(value = ["/cashcards"])
class CashCardController(
    private val repository: CashCardRepository
) {

    @GetMapping(value = ["/{requestedId}"])
    private fun findById(@PathVariable requestedId: Long, principal: Principal): ResponseEntity<CashCard> =
        repository.findByIdAndOwner(requestedId, principal.name)
            ?.let { ResponseEntity.ok(it) }
            ?: ResponseEntity.notFound().build()

    @PostMapping
    private fun createCashCard(@RequestBody newCashCardRequest: CashCard, ucb: UriComponentsBuilder, principal: Principal): ResponseEntity<Unit> {
        val cashCardWithOwner = CashCard(null, newCashCardRequest.amount, principal.name)
        val savedCashCard = repository.save(cashCardWithOwner)
        val locationOfNewCashCard = ucb
            .path("cashcards/{id}")
            .buildAndExpand(savedCashCard.id)
            .toUri()
        return ResponseEntity.created(locationOfNewCashCard).build()
    }

    @GetMapping
    private fun findAll(pageable: Pageable, principal: Principal): ResponseEntity<List<CashCard>> {
        val page = repository.findByOwner(
            principal.name,
            PageRequest.of(
                pageable.pageNumber,
                pageable.pageSize,
                pageable.getSortOr(Sort.by(Sort.Direction.ASC, "amount"))
            )
        )
        return ResponseEntity.ok(page.content)
    }

    @PutMapping("/{requestedId}")
    private fun putCashCard(
        @PathVariable requestedId: Long,
        @RequestBody cashCardUpdate: CashCard,
        principal: Principal
    ): ResponseEntity<Unit> {
        val cashCard = repository.findByIdAndOwner(requestedId, principal.name)?: return ResponseEntity.notFound().build()
        val updatedCashCard = cashCard.copy(amount = cashCardUpdate.amount)
        repository.save(updatedCashCard)
        return ResponseEntity.noContent().build()
    }

    @DeleteMapping("/{id}")
    fun deleteCashCard(@PathVariable id: Long, principal: Principal): ResponseEntity<Unit> {
        if (repository.existsByIdAndOwner(id, principal.name)) {
            repository.deleteById(id)
            return ResponseEntity.noContent().build()
        }
        return ResponseEntity.notFound().build()
    }
}