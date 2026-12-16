package br.com.exemplo.integracao;

import java.time.Duration;

/**
 * Política de retry com backoff exponencial.
 * Só repete erro transitório (rede, 5xx, 429); erro de negócio
 * (4xx) não se resolve repetindo — vai direto para o log como ERRO.
 */
public record PoliticaRetry(int maxTentativas, Duration esperaInicial) {

    public static PoliticaRetry padrao() {
        return new PoliticaRetry(3, Duration.ofSeconds(1));
    }

    public boolean deveRepetir(int tentativa, Integer httpStatus, boolean erroDeRede) {
        if (tentativa >= maxTentativas) {
            return false;
        }
        if (erroDeRede) {
            return true;
        }
        return httpStatus != null && (httpStatus >= 500 || httpStatus == 429);
    }

    /** Espera da próxima tentativa: 1s, 2s, 4s... */
    public Duration espera(int tentativa) {
        return esperaInicial.multipliedBy(1L << Math.max(0, tentativa - 1));
    }
}
