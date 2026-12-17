# Metrocord

Cliente de Discord nativo escrito em **Rust**, com interface em **Slint** seguindo o **Material 3 (Material You)**.
O foco é ser **rápido e leve**: um único binário de ~21 MB, ~30 MB de RAM ao abrir.

> ⚠️ Usar clientes de terceiros viola os Termos de Serviço do Discord e pode, em tese, levar
> à suspensão da conta. Use por sua conta e risco.

> 📱 Há também um cliente Android nativo em **Kotlin + Material 3 Expressive** em
> [`android-kotlin/`](android-kotlin/README.md).

## Recursos

**Conta e conexão**
- Login por **QR code** (escaneie com o app do celular), e-mail/senha com **2FA** (app autenticador) ou token
- Gateway v9 com compressão zlib-stream, heartbeat, *resume* e reconexão automática
- Suporte a proxy HTTPS (`HTTPS_PROXY`/`NO_PROXY`) também no WebSocket

**Servidores e canais**
- Barra de servidores com **pastas**, badges de menção e indicador de não lidos
- Categorias recolhíveis, canais de texto, anúncios, **fórum**, **threads**, voz (mostra quem está na sala)
- Permissões calculadas localmente (canais ocultos não aparecem)
- Lista de membros com a lista preguiçosa do Discord (op 14), status e atividades
- Silenciar servidor/canal, marcar como lido, sair do servidor, aceitar convites, alterar apelido

**Mensagens**
- Markdown do Discord: negrito, itálico, sublinhado, tachado, código, blocos, citações, títulos, `-#`, listas,
  **spoilers** clicáveis, menções com cor do cargo, timestamps `<t:…>`, links mascarados
- Anexos com pré-visualização de imagens e visualizador em tela cheia, embeds (cards e mídia), stickers
- **Reações** (adicionar/remover), **enquetes** com votação, respostas, mensagens encaminhadas, threads,
  mensagens de sistema, comandos de apps
- Enviar, **editar** (↑ edita a última), apagar, responder, fixar, copiar texto/link/ID, marcar como não lida
- Envio otimista com reenvio em caso de falha, divisão automática acima de 2000 caracteres, upload de arquivos
- Autocompletar `@menções`, `#canais` e `:emoji:`; atalhos `/shrug`, `/tableflip`, `/unflip`, `/me`, `/spoiler`
- Seletor de emojis com busca e recentes, indicador de "digitando…"
- Mensagens fixadas e **busca** no servidor/DM

**Social**
- DMs e grupos, **amigos** (online, todos, pendentes, bloqueados), adicionar/remover/aceitar
- Perfis com bio, cargos, conexões e data de entrada
- Status (online, ausente, não perturbe, invisível) e status personalizado

**App**
- Tema **Material You** gerado a partir de qualquer cor: sistema, claro, escuro ou **AMOLED**
- Modo compacto, escala da interface, ocultar embeds/imagens, modo desenvolvedor
- Notificações nativas da área de trabalho
- **Ctrl+K** abre o seletor rápido, **Ctrl+,** abre as configurações, **Alt+↑/↓** troca de canal, **Esc** fecha painéis
- Layout responsivo (recolhe a lista de membros e a barra lateral em janelas estreitas)

## Desempenho

| Medida | Valor |
|---|---|
| Binário release (Linux x86_64, `strip`) | ~21 MB |
| RAM ao abrir (renderizador por software) | ~32 MB |
| RAM com aceleração por GPU (OpenGL/Mesa) | ~150 MB |

Por padrão o app usa o renderizador por software do Slint, que é o mais leve. Para usar OpenGL, ative
**Configurações → Avançado → Aceleração por GPU** (vale depois de reiniciar) ou rode com
`SLINT_BACKEND=winit-femtovg`.

Outras escolhas para manter o app leve: um único runtime tokio de uma thread para a rede, cache de imagens
com LRU limitado a 48 MB, imagens pedidas já redimensionadas ao CDN em WebP, e histórico limitado por canal.

## Compilando

Precisa do Rust estável (1.85+).

```sh
cargo build --release
./target/release/metrocord
```

No Linux também são necessários os pacotes de sistema do winit/fontconfig, por exemplo no Debian/Ubuntu:

```sh
sudo apt install libxkbcommon-x11-0 libfontconfig1 libwayland-client0
# para compilar: libfontconfig-dev
```

Recursos opcionais do Cargo (ligados por padrão): `notifications` (notificações nativas) e
`file-dialog` (seletor de arquivos). Para o binário mínimo:

```sh
cargo build --release --no-default-features
```

### Variáveis de ambiente

| Variável | Efeito |
|---|---|
| `METROCORD_TOKEN` | Entra com esse token, ignorando o salvo |
| `METROCORD_BUILD_NUMBER` | Sobrescreve o `client_build_number` enviado ao Discord |
| `METROCORD_DEMO=1` | Abre com dados fictícios, sem rede (útil para testar a interface) |
| `SLINT_BACKEND` | Força o backend/renderizador do Slint |

As configurações ficam em `~/.config/metrocord/config.json` (permissão 0600, porque guarda o token).

## Limitações conhecidas

- Sem **voz/vídeo/compartilhamento de tela**: exigiria UDP, Opus e a criptografia ponta a ponta DAVE
- GIFs aparecem como imagem estática; stickers Lottie não são renderizados
- Emojis personalizados dentro do texto aparecem como `:nome:` (nas reações e no seletor aparecem normalmente)
- Colar imagens com Ctrl+V ainda não é suportado (use o botão de anexar)
- Captcha não é resolvido no app: se o login pedir captcha, entre pelo QR code

## Estrutura

```
src/discord/   gateway, REST, login por QR, WebSocket com proxy, modelos
src/store.rs   estado local (servidores, canais, mensagens, permissões, não lidos)
src/app.rs     lógica da interface e ações
src/render.rs  conversão do estado para os modelos do Slint
src/markdown.rs markdown do Discord → texto estilizado
ui/            interface em Slint (componentes Material 3)
```

## Créditos

- Ícones: [Material Symbols](https://fonts.google.com/icons) (Apache 2.0)
- Dados de emoji: [gemoji](https://github.com/github/gemoji) (MIT)
