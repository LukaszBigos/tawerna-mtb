package pl.tawerna.api

import com.jayway.jsonpath.JsonPath
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.mock.web.MockHttpSession
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.context.TestPropertySource
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.content
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.header
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import pl.tawerna.api.bike.domain.Bike
import pl.tawerna.api.bike.domain.BikeApplicationService
import pl.tawerna.api.bike.infra.http.BikeRestController
import pl.tawerna.api.location.domain.DifficultyLevel
import pl.tawerna.api.location.domain.Location
import pl.tawerna.api.location.domain.LocationApplicationService
import pl.tawerna.api.location.domain.PlaceType
import pl.tawerna.api.location.domain.Trail
import pl.tawerna.api.location.infra.http.CorsConfig
import pl.tawerna.api.location.infra.http.LocationRestController
import pl.tawerna.api.security.ApiSecurityConfiguration
import pl.tawerna.api.security.AdminAuthController
import pl.tawerna.api.security.CsrfTokenController

@WebMvcTest(
    controllers = [
        LocationRestController::class,
        BikeRestController::class,
        CsrfTokenController::class,
        AdminAuthController::class
    ]
)
@Import(ApiSecurityConfiguration::class, CorsConfig::class)
@TestPropertySource(properties = ["API_ADMIN_USERNAME=test-admin", "API_ADMIN_PASSWORD=test-password"])
class ApiSecurityAccessTests @Autowired constructor(
    private val mockMvc: MockMvc
) {
    @MockitoBean
    private lateinit var locationApplicationService: LocationApplicationService

    @MockitoBean
    private lateinit var bikeApplicationService: BikeApplicationService

    @Test
    fun `location reads are public`() {
        Mockito.`when`(locationApplicationService.getAllLocations()).thenReturn(emptyList())

        mockMvc.perform(get("/api/v1/locations"))
            .andExpect(status().isOk)
            .andExpect(content().json("[]"))
    }

    @Test
    fun `bike reads are public`() {
        Mockito.`when`(bikeApplicationService.getAllBikes()).thenReturn(emptyList())

        mockMvc.perform(get("/api/v1/bikes"))
            .andExpect(status().isOk)
            .andExpect(content().json("[]"))
    }

    @Test
    fun `csrf endpoint returns a token and session`() {
        val result = mockMvc.perform(get("/api/v1/csrf"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.token").isNotEmpty)
            .andReturn()

        val csrfToken = JsonPath.read<String>(result.response.contentAsString, "$.token")
        assertTrue(csrfToken.isNotBlank())
        assertNotNull(result.request.getSession(false))
    }

    @Test
    fun `admin check rejects anonymous users`() {
        mockMvc.perform(get("/api/v1/auth/admin-check"))
            .andExpect(status().isUnauthorized)
    }

    @Test
    fun `admin check accepts the configured administrator`() {
        mockMvc.perform(get("/api/v1/auth/admin-check").with(httpBasic("test-admin", "test-password")))
            .andExpect(status().isOk)
            .andExpect(content().json("""{"authenticated":true}"""))
    }

    @Test
    fun `browser preflight allows credentials and csrf header from the frontend origin`() {
        mockMvc.perform(
            options("/api/v1/locations")
                .header("Origin", "http://localhost:4200")
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "authorization,content-type,x-csrf-token")
        )
            .andExpect(status().isOk)
            .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"))
            .andExpect(header().string("Access-Control-Allow-Credentials", "true"))
    }

    @Test
    fun `admin can write with the csrf session token`() {
        val location = Location(
            id = 1,
            name = "Test location",
            description = "Test description",
            latitude = 49.0,
            longitude = 20.0,
            type = PlaceType.BIKE_PARK,
            youtubeVideoUrl = null,
            imageUrl = null,
            websiteUrl = null
        )
        Mockito.`when`(
            locationApplicationService.createLocation(
                Mockito.any(Location::class.java) ?: location
            )
        ).thenReturn(location)

        val tokenResult = mockMvc.perform(get("/api/v1/csrf"))
            .andExpect(status().isOk)
            .andReturn()
        val csrfToken = JsonPath.read<String>(tokenResult.response.contentAsString, "$.token")
        val session = tokenResult.request.getSession(false) as MockHttpSession

        mockMvc.perform(
            post("/api/v1/locations")
                .with(httpBasic("test-admin", "test-password"))
                .session(session)
                .header("X-CSRF-TOKEN", csrfToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"name":"Test location","description":"Test description","latitude":49.0,"longitude":20.0,"type":"BIKE_PARK"}"""
                )
        ).andExpect(status().isCreated)
    }

    @Test
    fun `admin can create locations`() {
        val location = Location(
            id = 1,
            name = "Test location",
            description = "Test description",
            latitude = 49.0,
            longitude = 20.0,
            type = PlaceType.BIKE_PARK,
            youtubeVideoUrl = null,
            imageUrl = null,
            websiteUrl = null
        )
        Mockito.`when`(
            locationApplicationService.createLocation(
                Mockito.any(Location::class.java) ?: location
            )
        )
            .thenReturn(location)

        mockMvc.perform(
            post("/api/v1/locations")
                .with(httpBasic("test-admin", "test-password"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"name":"Test location","description":"Test description","latitude":49.0,"longitude":20.0,"type":"BIKE_PARK"}"""
                )
        ).andExpect(status().isCreated)
    }

    @Test
    fun `admin can add trails`() {
        val updatedLocation = Location(
            id = 1,
            name = "Test location",
            description = "Test description",
            latitude = 49.0,
            longitude = 20.0,
            type = PlaceType.BIKE_PARK,
            youtubeVideoUrl = null,
            imageUrl = null,
            websiteUrl = null,
            trails = listOf(
                Trail(
                    id = 1,
                    name = "Test trail",
                    lengthInMeters = 1200,
                    difficulty = DifficultyLevel.BLUE_FLOW
                )
            )
        )
        Mockito.`when`(
            locationApplicationService.addTrailToLocation(
                Mockito.eq(1L),
                Mockito.any(Trail::class.java) ?: updatedLocation.trails.first()
            )
        ).thenReturn(updatedLocation)

        mockMvc.perform(
            post("/api/v1/locations/1/trails")
                .with(httpBasic("test-admin", "test-password"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"name":"Test trail","lengthInMeters":1200,"difficulty":"BLUE_FLOW"}"""
                )
        ).andExpect(status().isCreated)
    }

    @Test
    fun `admin can create bikes`() {
        val bike = Bike(
            id = 1,
            brand = "Test",
            model = "Bike",
            year = 2025,
            category = "Enduro",
            description = "Test bike"
        )
        Mockito.`when`(
            bikeApplicationService.createBike(Mockito.any(Bike::class.java) ?: bike)
        )
            .thenReturn(bike)

        mockMvc.perform(
            post("/api/v1/bikes")
                .with(httpBasic("test-admin", "test-password"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"brand":"Test","model":"Bike","year":2025,"category":"Enduro","description":"Test bike"}"""
                )
        ).andExpect(status().isCreated)
    }

    @Test
    fun `admin can delete bikes`() {
        Mockito.`when`(bikeApplicationService.deleteBike(1L)).thenReturn(true)

        mockMvc.perform(
            delete("/api/v1/bikes/1")
                .with(httpBasic("test-admin", "test-password"))
                .with(csrf())
        )
            .andExpect(status().isNoContent)
    }

    @Test
    fun `anonymous users cannot create locations`() {
        mockMvc.perform(
            post("/api/v1/locations")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"name":"Test location","description":"Test description","latitude":49.0,"longitude":20.0,"type":"BIKE_PARK"}"""
                )
        ).andExpect(status().isUnauthorized)
    }

    @Test
    fun `anonymous users cannot add trails`() {
        mockMvc.perform(
            post("/api/v1/locations/1/trails")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"name":"Test trail","lengthInMeters":1200,"difficulty":"BLUE_FLOW"}"""
                )
        ).andExpect(status().isUnauthorized)
    }

    @Test
    fun `anonymous users cannot create bikes`() {
        mockMvc.perform(
            post("/api/v1/bikes")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"brand":"Test","model":"Bike","year":2025,"category":"Enduro","description":"Test bike"}"""
                )
        ).andExpect(status().isUnauthorized)
    }

    @Test
    fun `anonymous users cannot delete bikes`() {
        mockMvc.perform(
            delete("/api/v1/bikes/1")
                .with(csrf())
        ).andExpect(status().isUnauthorized)
    }

    @Test
    fun `users without admin role cannot create locations`() {
        mockMvc.perform(
            post("/api/v1/locations")
                .with(user("regular-user").roles("USER"))
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """{"name":"Test location","description":"Test description","latitude":49.0,"longitude":20.0,"type":"BIKE_PARK"}"""
                )
        ).andExpect(status().isForbidden)
    }
}
