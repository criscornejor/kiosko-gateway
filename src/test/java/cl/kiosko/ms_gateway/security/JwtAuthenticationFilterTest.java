package cl.kiosko.ms_gateway.security;

import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class JwtAuthenticationFilterTest {

    @Test
    void apply_SinAuthorization_RetornaUnauthorized() {
        JwtUtil jwtUtil = mock(JwtUtil.class);
        JwtAuthenticationFilter filterFactory = new JwtAuthenticationFilter(jwtUtil);
        GatewayFilter filter = filterFactory.apply(new JwtAuthenticationFilter.Config());
        ServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/private").build());

        filter.filter(exchange, ex -> Mono.empty()).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
        verifyNoInteractions(jwtUtil);
    }

    @Test
    void apply_TokenValido_ContinuaCadena() {
        JwtUtil jwtUtil = mock(JwtUtil.class);
        JwtAuthenticationFilter filterFactory = new JwtAuthenticationFilter(jwtUtil);
        GatewayFilter filter = filterFactory.apply(new JwtAuthenticationFilter.Config());
        ServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/private")
                .header(HttpHeaders.AUTHORIZATION, "Bearer token-valido")
                .build());

        filter.filter(exchange, ex -> Mono.empty()).block();

        verify(jwtUtil).validateToken("token-valido");
    }

    @Test
    void apply_TokenInvalido_RetornaUnauthorized() {
        JwtUtil jwtUtil = mock(JwtUtil.class);
        doThrow(new IllegalArgumentException("bad token")).when(jwtUtil).validateToken("token-invalido");
        JwtAuthenticationFilter filterFactory = new JwtAuthenticationFilter(jwtUtil);
        GatewayFilter filter = filterFactory.apply(new JwtAuthenticationFilter.Config());
        ServerWebExchange exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/private")
                .header(HttpHeaders.AUTHORIZATION, "Bearer token-invalido")
                .build());

        filter.filter(exchange, ex -> Mono.empty()).block();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }
}
