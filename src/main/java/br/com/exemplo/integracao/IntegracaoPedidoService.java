package br.com.exemplo.integracao;

/**
 * Serviço de integração: amarra idempotência, envio e log.
 * Fluxo: registra PENDENTE (se a chave já existe, é duplicado e
 * nada é reenviado) -> envia com retry -> grava o desfecho.
 */
public class IntegracaoPedidoService {

    public enum Desfecho { CONFIRMADO, DUPLICADO, ERRO }

    private final LogIntegracaoRepository log;
    private final ClienteEcommerce cliente;

    public IntegracaoPedidoService(LogIntegracaoRepository log,
                                   ClienteEcommerce cliente) {
        this.log = log;
        this.cliente = cliente;
    }

    public Desfecho enviarPedido(String idPedido, String json) throws Exception {
        String chave = "pedido-" + idPedido;

        boolean novo = log.registrarPendente(chave, "SAIDA", "/pedidos",
                "pedido " + idPedido);
        if (!novo) {
            return Desfecho.DUPLICADO;
        }

        ClienteEcommerce.Resultado r = cliente.enviarPedido(chave, json);
        if (r.sucesso()) {
            log.atualizarStatus(chave, "CONFIRMADO", r.tentativas(),
                    r.httpStatus(), null);
            return Desfecho.CONFIRMADO;
        }
        log.atualizarStatus(chave, "ERRO", r.tentativas(), r.httpStatus(),
                resumir(r.corpo()));
        return Desfecho.ERRO;
    }

    private String resumir(String texto) {
        if (texto == null) {
            return null;
        }
        return texto.length() > 1000 ? texto.substring(0, 1000) : texto;
    }
}
