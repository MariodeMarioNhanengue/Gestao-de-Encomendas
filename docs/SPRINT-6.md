# Sprint 6: Qualidade, segurança e produção

**Objetivo do documento:** testes de integração, revisão de segurança, política de retenção do BI, desempenho e preparação do deploy.
**Atenção:** o deploy em si (Vercel, Render/Railway, MySQL, domínio) é feito por si, com as suas contas. Aqui ficam o código preparado e o guia: `docs/DEPLOY.md`.

## O que foi feito

### Revisão de segurança (RNF01, RNF02)
| Risco encontrado | Correção |
|---|---|
| O login não limitava tentativas (força bruta) | Máx. 10 falhas por IP e 20 por email em 15 min; depois, 429. Um login certo limpa as falhas |
| O login respondia mais depressa a emails inexistentes (revela quem é admin) | Faz sempre a comparação BCrypt e dá a mesma mensagem |
| Criar encomenda e pedir orçamento sem limite (inundação) | `LimiteTaxaFilter`: 20 encomendas e 120 orçamentos por IP em 10 min (configurável) |
| Em produção podia arrancar com `STORAGE=local` (fotos perdiam-se a cada deploy), CORS em `localhost`, JWT de exemplo ou sem email | `ValidarConfiguracaoProducao`: a API **recusa arrancar** e diz o que corrigir |
| Atrás do proxy do alojamento o IP seria o do proxy (limites partilhados por todos) | `server.forward-headers-strategy=native` só para proxies de redes privadas |
| Erros podiam expor detalhes | No perfil `prod`: `include-message`, `include-stacktrace` e `include-binding-errors` a `never` |
| API sem cabeçalhos de proteção | `Content-Security-Policy: default-src 'none'`, `frame-ancestors 'none'`, `Referrer-Policy: no-referrer` |
| Site sem cabeçalhos de segurança | `vercel.json`: CSP, HSTS, X-Frame-Options, Referrer-Policy, Permissions-Policy, cache dos ficheiros |
| Dockerfile construía com Java 17 e corria em Java 25; corria como root | Java 21 nos dois passos, utilizador sem privilégios, limite de memória |

### Retenção da foto do BI (RN13)
- Migração **V5**: `eliminado_em` e `caminho_ficheiro` passa a aceitar nulo.
- Todos os dias às **03:30 (Maputo)** e **ao arrancar** (apanha o atraso de servidores que adormecem), `RetencaoDocumentosService` elimina as fotos com `eliminar_apos` passado.
- **Não elimina** se o cliente tiver encomendas em curso (tenta no dia seguinte).
- Apaga o ficheiro; o registo fica, sem ficheiro, com a data de eliminação (prova do consentimento e da eliminação). Se não conseguir apagar o ficheiro, **não** marca como eliminado e repete.
- O painel passa a mostrar "Sem foto do BI" e o endereço da foto dá 404.
- Prazo: `BI_RETENTION_DAYS` (90, provisório, a confirmar).

### Desempenho (RNF03)
- Imagens do Cloudinary pedidas já redimensionadas e em WebP/AVIF automático (`f_auto,q_auto,w_...`), com `srcset`/`sizes`, carregamento diferido e prioridade na foto principal.
- O painel do admin é carregado à parte (`React.lazy`): o site dos clientes não o descarrega.
- Compressão das respostas JSON e ligação à base de dados com pool pequeno no perfil `prod`.

### Testes de integração (RNF06)
- `FluxoEncomendaIntegrationTest` usa um **MySQL 8 real** (Testcontainers): corre as migrações V1 a V5, valida o mapeamento JPA e percorre o fluxo: encomendar, consultar, painel, foto do BI, estados, cancelar (stock volta) e retenção.
- **Vendas simultâneas:** 6 pedidos ao mesmo tempo para 3 unidades têm de dar exatamente 3 encomendas e 3 recusas (RN17).
- Bloqueio do login por tentativas repetidas.
- **Precisa de Docker.** Sem Docker o teste é ignorado (não falha). No GitHub Actions corre sempre.
- Testes unitários novos: `ConfigProducaoTest`, `AuthServiceTest`, `LimiteTaxaFilterTest`, `RetencaoDocumentosServiceTest`, `imagens.test.js`.

### CI
- Java 21, e um novo trabalho `docker` que constrói a imagem de produção a cada push.

## Como testar
```bash
cd backend && mvn clean verify          # inclui o teste de integração se tiver Docker
cd frontend && npm test && npm run build
```
Para ver a retenção sem esperar: altere `eliminar_apos` de um documento para uma data passada, com a encomenda entregue ou cancelada, e reinicie o backend. O log mostra "Retenção do BI: 1 eliminadas".

## Definition of Done
- [ ] `mvn clean verify` passa (com Docker, inclui o teste de integração) e `npm test` + `npm run build` passam.
- [ ] 10 logins errados seguidos do mesmo IP dão 429.
- [ ] Em produção, com `STORAGE=local`, a API recusa arrancar e explica porquê.
- [ ] Uma foto de BI com prazo passado é eliminada (ficheiro apagado, `eliminado_em` preenchido) e deixa de aparecer no painel.
- [ ] Segredos fora do Git e trocados (`docs/DEPLOY.md`, passo 0).
- [ ] Deploy feito e a lista de verificação de `docs/DEPLOY.md` (secção 7) toda cumprida.

## Limitações conhecidas (a ter em conta)
- **Sem testes E2E no navegador** (Playwright/Cypress): o documento previa-os. O fluxo está coberto por testes de integração da API e por testes do código do frontend, mas ninguém clica nos ecrãs automaticamente.
- **Sem teste de carga** nem medição real dos 3 s em 4G (RNF03): meça com o Lighthouse no site em produção.
- Os limites de tentativas são **em memória**: valem para uma só instância e perdem-se ao reiniciar. Com várias instâncias é preciso Redis.
- Se o servidor gratuito adormecer, as notificações em curso e a retenção só correm quando acordar.
- Os logs são texto simples (não JSON estruturado, RNF08). Chegam para o Render, mas não para ferramentas de análise.
- Não há deteção de BI duplicado com telefones diferentes nem 2FA para o admin.
- Cloudinary `authenticated`, SMTP e CallMeBot só se confirmam em produção.
- Foto do BI: o ficheiro mantém os metadados (EXIF, como localização). Não são removidos.
