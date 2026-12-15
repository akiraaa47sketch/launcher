# Glass Launcher

Launcher de tela inicial para Android com efeito de vidro (glassmorphism) roxo:
relógio, clima, bateria, música, pesquisa do Google, apps em blocos de vidro e
dock. Funciona no Android 8.0 ou mais novo.

![Tela inicial, gaveta de apps e menu de app](docs/preview.jpg)

## Instalar no celular

1. No celular, abra o navegador (Chrome), entre na sua conta do GitHub (o
   repositório é privado) e acesse
   **https://github.com/akiraaa47sketch/launcher/releases/latest**
2. Em *Assets*, toque em **GlassLauncher.apk** para baixar.
3. Abra o arquivo baixado. Se o Android pedir, permita que o navegador
   *instale apps desconhecidos* e toque em **Instalar**.
4. Para usar como tela inicial, aperte o botão **Início** e escolha
   **Glass Launcher → Sempre**. Se não aparecer a pergunta:
   *Configurações → Apps → Apps padrão → App da tela inicial → Glass Launcher*
   (o nome do menu muda um pouco de celular para celular).

> O APK também fica nos *Artifacts* de cada execução em **Actions**, mas lá
> ele vem dentro de um `.zip`; pelo **Releases** é mais simples.

## Permissões (todas opcionais)

| Permissão | Para quê |
|---|---|
| Localização | Clima da cidade onde você está. Sem ela, usa a cidade escolhida nas configurações (padrão: Itapetininga). |
| Agenda | Mostrar no relógio o próximo evento do dia. |
| Acesso a notificações | Card de música: ver o que está tocando e controlar Spotify, YouTube Music, Deezer etc. |

**Acesso a notificações no Android 13 ou mais novo:** como o app não vem da
Play Store, o Android bloqueia essa opção até você liberar:
*Configurações → Apps → Glass Launcher → ⋮ (canto superior direito) →
Permitir configurações restritas*. Depois toque no card de música (ou em
*Controle de música* nas configurações do launcher) e ative o Glass Launcher.

## Como usar

| Gesto | O que faz |
|---|---|
| Deslizar para cima (ou botão ⋮⋮⋮ do dock) | Gaveta com todos os apps e busca |
| Deslizar para baixo | Abre a barra de notificações |
| Deslizar para os lados | Outras páginas de apps |
| Tocar e segurar um app | Trocar, remover, informações do app, desinstalar |
| Tocar num espaço vazio (+) | Escolher um app para aquele lugar |
| Tocar e segurar o fundo | Configurações do launcher |

Os cards também respondem ao toque: relógio → alarmes,
clima → previsão completa, linha de eventos → agenda, bateria → uso da bateria, música → abre o player
(com tocar/pausar, anterior, próxima, aleatório e saída de áudio), Google →
pesquisa, microfone → pesquisa por voz, câmera colorida → Google Lens.

Nas configurações (segure o fundo) dá para trocar o papel de parede por uma
foto da galeria, voltar ao papel de parede roxo original, aplicá-lo também na
tela de bloqueio, escolher a cidade do clima e baixar atualizações.

## Atualizações

Cada alteração enviada ao GitHub dispara o **GitHub Actions**
(`.github/workflows/build.yml`), que compila um APK assinado e publica uma
nova versão em **Releases** (1.0.1, 1.0.2, …). Para atualizar, segure o fundo
da tela → **Baixar atualização** e instale por cima: os apps, o layout e as
configurações são mantidos, porque todo APK é assinado com a mesma chave.

## Para desenvolver

- APK: `./gradlew assembleRelease` → `app/build/outputs/apk/release/`
- Capturas de tela (Robolectric + Roborazzi, com dados iguais aos da imagem de
  referência): `./gradlew recordRoborazziDebug` → `app/screenshots/`
- Papel de parede padrão: `python3 tools/wallpaper/generate_wallpaper.py`
  (precisa de `numpy` e `Pillow`)
- Assinatura: `keystore/glass-launcher.jks` (alias e senhas `glasslauncher`).
  A chave fica no repositório, que é privado, para que todo APK gerado pelo CI
  instale por cima do anterior. Se o repositório for tornado público, gere uma
  chave nova e passe-a para o CI por *GitHub Secrets*.

Feito em Kotlin com Jetpack Compose.
