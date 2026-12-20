# Metrocord para Android (Kotlin + Material 3 Expressive)

Cliente leve do Discord para Android, escrito em Kotlin com Jetpack Compose e
**Material 3 Expressive** (formas, movimento e componentes expressivos:
`MaterialExpressiveTheme`, `LoadingIndicator`, `LinearWavyProgressIndicator`,
`ToggleButton`/grupos conectados, `MaterialShapes`).

> ⚠️ **Aviso:** clientes de terceiros violam os Termos de Serviço do Discord e
> contas podem ser suspensas. Use por sua conta e risco.

## Leveza

- APK release de ~4 MB sem a biblioteca de chamadas (~7 MB com ela) (dex sem compressão, ~2 MB compactado para download), R8 + shrink de recursos.
- Sem Retrofit, Room, Hilt, kotlinx.serialization ou biblioteca de navegação:
  OkHttp + `org.json` da plataforma + estado do Compose.
- Uma única conexão de Gateway (JSON + zlib-stream), imagens via Coil 3 com cache em disco.
- Emojis Unicode a partir de um TSV de 65 KB (gemoji), sem fontes extras.

## Funções

Baseadas nos endpoints documentados em [docs.discord.food](https://docs.discord.food).

- **Login:** e-mail/senha, MFA (autenticador, SMS, backup), token, e login pelo
  navegador embutido (para captcha, QR code ou passkey); recuperação de senha.
- **Gateway:** READY/READY_SUPPLEMENTAL, retomada de sessão, reconexão com backoff,
  lista de membros lazy (op 37), presenças, digitação, estados de voz, sessões.
- **Mensagens:** enviar, editar (incl. `s/velho/novo`), apagar, responder (com ou sem
  ping), encaminhar, fixar, reações (Unicode e personalizadas), enquetes (criar,
  votar, encerrar), anexos múltiplos com spoiler, mensagens silenciosas, threads
  a partir de mensagens, publicar em canais de anúncio, marcar como não lida,
  salvar para depois, denunciar, copiar link/ID, rascunhos por canal.
- **Renderização:** Markdown do Discord completo (negrito, itálico, sublinhado,
  riscado, spoilers, blocos de código com realce, citações, títulos, subtexto,
  listas, menções, canais, cargos, timestamps `<t:..>`, emojis, links mascarados),
  embeds, figurinhas, imagens/vídeos/áudio, componentes v1 e v2 (botões, selects,
  seções, galerias, containers), mensagens do sistema, mensagens efêmeras.
- **Comandos de aplicativo:** autocompletar `/comandos`, opções, subcomandos e
  interações com botões/menus.
- **Servidores:** pastas, entrar por convite, criar (do zero ou por modelo),
  explorar servidores, sair, marcar como lido, apelido no servidor, notificações
  por servidor/canal (silenciar com duração, níveis, @everyone/cargos), eventos
  (listar, criar, marcar interesse), threads e fóruns (tags, posts, arquivados,
  privados), canais de anúncio (seguir), status de canal de voz.
- **Administração:** visão geral do servidor, cargos com editor de permissões,
  membros e moderação (expulsar, banir, castigo, apelido, cargos), banimentos,
  convites, emojis (enviar/renomear/apagar), figurinhas, webhooks, integrações,
  AutoMod, registro de auditoria, remoção de inativos, modelos, criar/editar/
  apagar canais.
- **Social:** amigos (online, todos, pendentes, bloqueados, sugestões), pedidos de
  amizade por nome de usuário, bloquear/ignorar, apelido de amigo, notas,
  DMs e grupos (criar, adicionar/remover pessoas), pedidos de mensagem,
  perfis completos (banner, bio, insígnias, atividades, conexões, servidores e
  amigos em comum), menções recentes, busca de mensagens com filtros.
- **Conta e configurações:** avatar, nome de exibição, usuário, e-mail, senha,
  bio, pronomes, HypeSquad, privacidade (DMs, pedidos de mensagem, filtro de
  conteúdo, quem pode adicionar), sessões ativas, conexões, status e status
  personalizado, desativar/excluir conta.
- **Android:** notificações com estilo de conversa, resposta direta e "marcar
  como lido", serviço opcional em primeiro plano para manter a conexão, links
  `discord.gg`/`discord.com` abrem no app, compartilhar texto/arquivos para o app,
  tema dinâmico (Material You), AMOLED, modo compacto, escala de fonte, layout de
  duas/três colunas em tablets.
- **Novas:** mensagens de voz (Opus/OGG, Android 10+, com forma de onda), seletor
  de GIFs (Tenor via Discord) e de figurinhas, editor de permissões por canal
  (cargos e membros, permitir/herdar/negar), autenticação em dois fatores (ativar
  com app autenticador, códigos de backup, desativar) com pedido de verificação
  para ações sensíveis, "Canais e cargos" (integração do servidor) e formulário de
  verificação de membro.
- **Contas e QR:** login por QR code (protocolo remote auth: o QR aparece aqui e outro
  aparelho conectado aprova), aprovar login de outro aparelho pelo link do QR (a câmera do
  celular abre o link no app) e várias contas com troca rápida.

- **Chamadas de voz:** canais de voz de servidor, chamadas em DM e grupo (tocar,
  atender, recusar), mudo, ensurdecer, alto-falante, anel de quem está falando,
  pílula flutuante e serviço em primeiro plano. Usa o gateway de voz v8, UDP com
  `aead_aes256_gcm_rtpsize`, Opus e criptografia de ponta a ponta **DAVE** (obrigatória
  no Discord desde março de 2026) via [libdave](https://github.com/discord/libdave),
  com o código de privacidade para conferir com os outros participantes.

- **Palco e efeitos:** pedir para falar / baixar a mão, subir ao palco, virar ouvinte,
  tema do palco; soundboard (sons padrão e do servidor, tocados para todos) e reações
  rápidas em emoji na chamada; menu do participante (convidar para falar, mover para a
  plateia, silenciar/ensurdecer no servidor, desconectar).
- **Conta (extra):** aplicativos autorizados (revogar), Nitro (assinaturas, impulsos:
  aplicar/remover/reativar, presentes criados, histórico de pagamentos, resgatar
  `discord.gift`), situação da conta (Central de Segurança, violações e pedido de
  revisão), links de amizade, preferências de e-mail, telefone (adicionar por SMS e
  remover), pedir cópia dos dados e Central da Família.
- **Servidor (extra):** solicitações de entrada (aprovar/recusar com motivo), nível de
  MFA da moderação, link personalizado, widget, tela de boas-vindas, soundboard do
  servidor (enviar/apagar sons), impulsos, estatísticas (engajamento e crescimento),
  banir vários de uma vez, tags de fórum, remover uma reação de todos.
- **Descobrir:** missões (aceitar e resgatar recompensa), diretório de apps e bots
  (adicionar a um servidor ou à sua conta), resumos de conversa, membros da thread,
  quem votou em cada opção de enquete.
- **Todos os endpoints:** cada um dos 975 endpoints do discord.food tem uma função
  (`net/Api.kt` à mão, `net/Endpoints.kt` gerado por `tools/gen_endpoints.py`), e
  Configurações → Avançado → **Explorador da API** lista todos, com busca, e chama
  qualquer um com parâmetros, consulta e corpo JSON.

Não implementado na interface: vídeo e transmissão de tela, compras na loja e as
ferramentas de desenvolvedor de aplicativos (essas rotas ficam acessíveis pelo
Explorador da API). Tradução por IA não existe porque os endpoints `/ai/*` são só
para funcionários do Discord.

## Biblioteca nativa (chamadas)

`app/src/main/jniLibs/<abi>/libmetrodave.so` (arm64-v8a ~2,7 MB, armeabi-v7a ~1,7 MB, x86_64 ~3 MB) junta libdave, mlspp,
BoringSSL e Opus, com uma camada JNI própria em `native/jni`. Para recompilar (NDK r29
e CMake 3.31 no SDK):

```sh
for abi in arm64-v8a armeabi-v7a x86_64; do native/build-dave.sh $abi; done   # baixa, compila e copia .so + licenças
```

Há builds para celulares de 64 e 32 bits (ARM) e para emuladores/Chromebooks (x86_64). As
licenças (MIT, BSD-2, ISC/OpenSSL, BSD-3) ficam em `app/src/main/assets/licenses/`.

## Depuração

Configurações → Avançado → **Depuração e logs** (ou aba Você): logs de REST, Gateway e
erros (com filtros, cópia e compartilhamento), painel de estado (conexão, caches, eventos
recebidos, memória) e relatório automático de crash na próxima abertura. O token nunca é
registrado.

## Testes

Os testes rodam na JVM com Robolectric, sem emulador, contra um **servidor Discord falso**
(REST, CDN e Gateway com zlib-stream) em `app/src/test`:

- `GatewayStoreTest`: READY, mensagens ao vivo, resume, sessão nova, envio otimista,
  edição, exclusão, reações, ack, digitação e presença.
- `ApiCoverageTest`: chama cada função de `Api` e `Endpoints` e confere método + rota com
  os endpoints do discord.food (`app/src/main/assets/endpoints.tsv`); falha se algum
  endpoint ficar sem função. Gera `app/build/reports/api-coverage.md`.
- `VoiceTest`/`VoiceSessionTest`: RTP cifrado (ida, volta, extensão, adulteração),
  descoberta de IP, código de privacidade (vetor da libdave) e o fluxo completo do
  gateway de voz + UDP contra um servidor de voz falso.
- `ScreensTest`: abre todas as telas (e gestos) e salva capturas em `app/build/shots/`.
- `ExtrasTest`: telas e ações das funções extras (Nitro, situação da conta, solicitações
  de entrada, estatísticas, missões, diretório de apps, explorador da API, palco,
  soundboard), conferindo as requisições enviadas.

```sh
./gradlew :app:testDebugUnitTest
```

## Compilar

Requer JDK 17+ e Android SDK (platform 37.2).

```sh
cd android-kotlin
echo "sdk.dir=/caminho/para/android-sdk" > local.properties
./gradlew :app:assembleRelease
# APK: app/build/outputs/apk/release/app-release.apk
```

O build release é assinado com a chave de debug para facilitar a instalação;
troque `signingConfig` para distribuir.
