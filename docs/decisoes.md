# Decisões de integração

Registro curto das decisões que sustentam este projeto — o tipo de
nota que evita retrabalho quando a integração muda de dono.

1. **Chave de idempotência determinística** (`pedido-<id>`), não
   aleatória: reprocessar o mesmo pedido gera a mesma chave e o
   banco deduplica. Chave aleatória por tentativa não deduplica nada.
2. **Registrar antes de enviar.** Se o processo morre entre enviar e
   gravar, o log mostra `PENDENTE` e a reconciliação sabe onde olhar.
   Gravar só depois do sucesso esconde justamente o caso perigoso.
3. **Retry só em transitório.** 4xx é resposta definitiva do outro
   lado; repetir consome fila e atrasa o erro real de chegar ao suporte.
4. **Log no banco do ERP**, não só em arquivo: quem opera o legado
   consulta com SQL, sem depender de acesso ao servidor da integração.
5. **Payload resumido, não integral**, no log: auditoria sem virar
   depósito de dado pessoal ou comercial desnecessário.
