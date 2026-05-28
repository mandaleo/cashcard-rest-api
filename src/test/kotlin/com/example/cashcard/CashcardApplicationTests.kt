package com.example.cashcard

import com.jayway.jsonpath.DocumentContext
import com.jayway.jsonpath.JsonPath
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.resttestclient.TestRestTemplate
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate
import org.springframework.boot.resttestclient.exchange
import org.springframework.boot.resttestclient.getForEntity
import org.springframework.boot.resttestclient.postForEntity
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.HttpEntity
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.test.annotation.DirtiesContext
import kotlin.test.fail

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
//@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
@AutoConfigureTestRestTemplate
class CashcardApplicationTests {

    @Autowired
    lateinit var restTemplate: TestRestTemplate

    @Test
    fun shouldReturnACashCardWhenDataIsSaved() {
        val response: ResponseEntity<String> = restTemplate
            .withBasicAuth("sarah1", "abc123")
            .getForEntity<String>("/cashcards/99")

        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)

        val documentContext: DocumentContext = JsonPath.parse(response.body)

        val id: Number = documentContext.read("$.id")
        assertThat(id).isEqualTo(99)

        val amount: Double = documentContext.read("$.amount")
        assertThat(amount).isEqualTo(123.45)

    }

    @Test
    fun shouldNotReturnACashCardWithAnUnknownId() {
        val response: ResponseEntity<String> = restTemplate
            .withBasicAuth("sarah1", "abc123")
            .getForEntity<String>("/cashcards/1000")

        assertThat(response.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
        assertThat(response.body).isBlank
    }

    @Test
    @DirtiesContext
    fun shouldCreateANewCashCard() {
        val newCashCard = CashCard(null, 250.00, null)
        val createResponse = restTemplate
            .withBasicAuth("sarah1", "abc123")
            .postForEntity<Unit>("/cashcards", newCashCard)
        assertThat(createResponse.statusCode).isEqualTo(HttpStatus.CREATED)

        val locationOfNewCashCard = createResponse.headers.location
            ?: fail("Location header should not be null")

        val cashCardResponse = restTemplate
            .withBasicAuth("sarah1", "abc123")
            .getForEntity<String>(locationOfNewCashCard)
        assertThat(cashCardResponse.statusCode).isEqualTo(HttpStatus.OK)

        val documentContext = JsonPath.parse(cashCardResponse.body)
        val id = documentContext.read<Number>("$.id")
        val amount = documentContext.read<Double>("$.amount")

        assertThat(id).isNotNull
        assertThat(amount).isEqualTo(250.00)
    }

    @Test
    fun shouldReturnAllCashCardsWhenListIsRequested() {
        val response = restTemplate
            .withBasicAuth("sarah1", "abc123")
            .getForEntity<String>("/cashcards")
        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)

        val documentContext = JsonPath.parse(response.body)

        val cashCardCount = documentContext.read<Int>("$.length()")
        assertThat(cashCardCount).isEqualTo(3)

        val ids = documentContext.read<List<Int>>("$..id")
        assertThat(ids).containsExactlyInAnyOrder(99, 100, 101)

        val amounts = documentContext.read<List<Double>>("$..amount")
        assertThat(amounts).containsExactlyInAnyOrder(123.45, 1.0, 150.00)
    }

    @Test
    fun shouldReturnAPageOfCashCards() {
        val response = restTemplate
            .withBasicAuth("sarah1", "abc123")
            .getForEntity<String>("/cashcards?page=0&size=1")
        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)

        val documentContext = JsonPath.parse(response.body)

        val page = documentContext.read<List<Int>>("$[*]")
        assertThat(page.size).isEqualTo(1)

    }

    @Test
    fun shouldReturnASortedPageOfCashCards() {
        val response = restTemplate
            .withBasicAuth("sarah1", "abc123")
            .getForEntity<String>("/cashcards?page=0&size=1&sort=amount,desc")
        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)

        val documentContext = JsonPath.parse(response.body)

        val read = documentContext.read<List<Int>>("$[*]")
        assertThat(read.size).isEqualTo(1)

        val amount = documentContext.read<Double>("$[0].amount")
        assertThat(amount).isEqualTo(150.00)
    }

    @Test
    fun shouldReturnASortedPageOfCashCardsWithNoParametersAndUseDefaultValues() {
        val response = restTemplate
            .withBasicAuth("sarah1", "abc123")
            .getForEntity<String>("/cashcards")
        assertThat(response.statusCode).isEqualTo(HttpStatus.OK)

        val documentContext = JsonPath.parse(response.body)

        val read = documentContext.read<List<Int>>("$[*]")
        assertThat(read.size).isEqualTo(3)

        val amounts = documentContext.read<List<Double>>("$..amount")
        assertThat(amounts).containsExactly(1.00, 123.45, 150.00)
    }

    @Test
    fun shouldNotReturnACashCardWhenUsingBadCredentials() {
        val response = restTemplate
            .withBasicAuth("sarah1", "BAD-PASSWORD")
            .getForEntity<String>("/cashcards/99")

        assertThat(response.statusCode).isEqualTo(HttpStatus.UNAUTHORIZED)
    }

    @Test
    fun shouldRejectUsersWhoAreNotCardOwners() {
        val response = restTemplate
            .withBasicAuth("hank-owns-no-cards", "qrs456")
            .getForEntity<String>("/cashcards/99")

        assertThat(response.statusCode).isEqualTo(HttpStatus.FORBIDDEN)
    }

    @Test
    fun shouldNotAllowAccessToCashCardsTheyDoNotOwn() {
        val response = restTemplate
            .withBasicAuth("sarah1", "abc123")
            .getForEntity<String>("/cashcards/102")

        assertThat(response.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
    }

    @Test
    @DirtiesContext
    fun shouldUpdateAnExistingCashCard() {
        val cashCardUpdate = CashCard(null, 19.99, null)
        val request = HttpEntity<CashCard>(cashCardUpdate)
        val response = restTemplate
            .withBasicAuth("sarah1", "abc123")
            .exchange<Unit>("/cashcards/99", HttpMethod.PUT, request)
        assertThat(response.statusCode).isEqualTo(HttpStatus.NO_CONTENT)

        val getResponse = restTemplate
            .withBasicAuth("sarah1", "abc123")
            .getForEntity<String>("/cashcards/99")
        assertThat(getResponse.statusCode).isEqualTo(HttpStatus.OK)

        val documentContext = JsonPath.parse(getResponse.body)
        val id = documentContext.read<Number>("$.id")
        assertThat(id).isEqualTo(99)
        val amount = documentContext.read<Double>("$.amount")
        assertThat(amount).isEqualTo(19.99)
    }

    @Test
    @DirtiesContext
    fun shouldNotUpdateACashCardThatDoesNotExist() {
        val cashCardUpdate = CashCard(null, 19.99, null)
        val request = HttpEntity<CashCard>(cashCardUpdate)
        val response = restTemplate
            .withBasicAuth("sarah1", "abc123")
            .exchange<Unit>("/cashcards/9999999", HttpMethod.PUT, request)
        assertThat(response.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
    }

    @Test
    @DirtiesContext
    fun shouldDeleteAnExistingCashCard() {
        val response = restTemplate
            .withBasicAuth("sarah1", "abc123")
            .exchange<Unit>("/cashcards/99", HttpMethod.DELETE, null)
        assertThat(response.statusCode).isEqualTo(HttpStatus.NO_CONTENT)

        val getResponse = restTemplate
            .withBasicAuth("sarah1", "abc123")
            .getForEntity<String>("/cashcards/99")
        assertThat(getResponse.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
    }

    @Test
    fun shouldNotDeleteACashCardThatDoesNotExist() {
        val deleteResponse = restTemplate
        .withBasicAuth("sarah1", "abc123")
        .exchange<Unit>("/cashcards/9999999", HttpMethod.DELETE, null)
        assertThat(deleteResponse.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
    }

    @Test
    fun shouldNotAllowDeletionOfCashCardsTheyDoNotOwn() {
        val deleteResponse = restTemplate
            .withBasicAuth("sarah1", "abc123")
            .exchange<Unit>("/cashcards/102", HttpMethod.DELETE, null)
        assertThat(deleteResponse.statusCode).isEqualTo(HttpStatus.NOT_FOUND)

        val getResponse = restTemplate
            .withBasicAuth("kumar2", "xyz789")
            .getForEntity<String>("/cashcards/102")
        assertThat(getResponse.statusCode).isEqualTo(HttpStatus.OK)
    }
}
