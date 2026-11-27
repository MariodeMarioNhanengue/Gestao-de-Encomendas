package mz.encomendas.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.web.multipart.MultipartFile;

/**
 * Dados do formulário de encomenda (multipart/form-data).
 * Não há campos de preço nem de total: o servidor calcula tudo (RN14), por isso qualquer valor
 * monetário enviado pelo navegador é simplesmente ignorado.
 */
public record PedidoForm(
        @NotNull(message = "Produto em falta") Long produtoId,
        @NotNull(message = "Indique a quantidade") @Min(value = 1, message = "A quantidade mínima é 1") Integer quantidade,
        @NotBlank(message = "O nome completo é obrigatório") @Size(max = 150, message = "Máximo 150 caracteres") String nomeCompleto,
        @NotBlank(message = "O número do BI é obrigatório") @BiMz String numeroBi,
        @NotBlank(message = "O telefone é obrigatório") @TelefoneMz String telefone,
        @NotNull(message = "Confirme que o número tem WhatsApp")
        @AssertTrue(message = "O número tem de ter WhatsApp para podermos contactá-lo") Boolean temWhatsapp,
        @Email(message = "Email inválido") @Size(max = 150, message = "Máximo 150 caracteres") String email,
        @NotNull(message = "Escolha a zona de entrega") Long zonaId,
        @NotBlank(message = "O bairro é obrigatório") @Size(max = 120, message = "Máximo 120 caracteres") String bairro,
        @Size(max = 255, message = "Máximo 255 caracteres") String enderecoDetalhe,
        @NotNull(message = "É necessário autorizar o tratamento do BI")
        @AssertTrue(message = "É necessário autorizar o tratamento do BI e da foto do BI") Boolean consentimento,
        @NotNull(message = "Envie a foto do BI") MultipartFile fotoBi) {}
