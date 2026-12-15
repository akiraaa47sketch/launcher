# Glass Launcher

Launcher de tela inicial para Android com efeito de vidro (glassmorphism):
relógio, clima, bateria, música, pesquisa do Google, agenda, previsão, notas,
widgets de outros apps, apps em blocos de vidro e dock. Apps e widgets mudam de
lugar arrastando com o dedo, dá para redimensionar e trocar tudo, e o vidro se
ajusta a qualquer papel de parede. Funciona no Android 8.0 ou mais novo.

![Tela inicial, gaveta de apps e menu de app](docs/preview.jpg)

![Editando a tela inicial, ajustes do vidro, outro papel de parede e mais widgets](docs/preview-customize.jpg)

![Arrastando um app, páginas passando como cartas e as opções de animação](docs/preview-drag.jpg)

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

## Como usar

| Gesto | O que faz |
|---|---|
| Deslizar para cima (ou botão ⋮⋮⋮ do dock) | Gaveta com todos os apps e busca (ela acompanha o dedo) |
| Deslizar para baixo | Abre a barra de notificações |
| Deslizar para os lados | Outras páginas |
| Tocar e segurar o fundo | Menu: editar, adicionar widget, papel de parede, aparência, configurações |
| Tocar e segurar um widget | Entra no modo de edição com esse widget escolhido |
| Tocar e segurar um app | Trocar, remover, editar a tela, informações do app, desinstalar |
| Segurar e arrastar um app ou widget | Muda de lugar (veja abaixo) |
| Tocar num espaço vazio (+) | Escolher um app para aquele lugar |
| Botão Início | Fecha o que estiver aberto e volta para a primeira página |

Os cards também respondem ao toque: relógio → alarmes,
clima → previsão completa, linha de eventos → agenda, bateria → uso da bateria, música → abre o player
(com tocar/pausar, anterior, próxima, aleatório e saída de áudio), Google →
pesquisa, microfone → pesquisa por voz, câmera colorida → Google Lens.

## Arrastar apps e widgets

Segure um app ou um widget e, sem soltar, arraste: as páginas encolhem um
pouco, o que está no caminho abre espaço e você vê onde ele vai ficar.

- **Apps:** solte em outro lugar da grade, no dock (se o lugar estiver ocupado,
  os dois trocam) ou embaixo do último bloco de uma página, que ganha uma grade
  nova. Da **gaveta** também dá: segure um app e arraste para a tela inicial.
- **Widgets:** solte entre duas linhas, ao lado de outros widgets (até 3 por
  linha) ou em outra página. No modo de edição, segure o contorno de uma grade
  de apps para levar o bloco inteiro.
- **Outra página:** pare o dedo na borda da tela e a página passa. Depois da
  última sempre aparece uma página vazia para soltar.
- **Remover** e **Desinstalar** aparecem no alto enquanto você arrasta: é só
  soltar em cima. O botão Início cancela e devolve tudo ao lugar.

## Personalizar a tela inicial

Segure um widget (ou segure o fundo → **Editar tela inicial**). No modo de
edição:

- **Toque num widget** para escolhê-lo. Arraste a **barra de baixo** para
  mudar a altura da linha e a **barra entre dois widgets** para mudar a
  largura de cada um.
- A barra de baixo vira uma barra de ferramentas: ↑ ↓ sobem ou descem a linha,
  ← → trocam o widget de lugar dentro da linha, os botões de juntar/separar
  põem o widget na linha de cima ou numa linha só dele, **‹ pág. / pág. ›**
  levam para outra página, e a lixeira remove.
- Sem nada escolhido, a barra tem **Widgets** (adicionar), **Página** (nova
  página), **Fundo** (papel de parede) e **Pronto**.

Widgets do próprio launcher: relógio, clima, bateria, música, pesquisa,
relógio analógico, agenda da semana, previsão dos próximos dias, nota (um
lembrete escrito por você), espaço vazio e linhas de apps. Em **De outros
apps** aparecem os widgets dos apps instalados (Spotify, Google, Agenda…):
eles ganham um fundo de vidro (o botão **vidro** do modo de edição tira esse
fundo, para widgets que já têm o próprio) e também podem ser redimensionados.

## Aparência

Segure o fundo → **Aparência**. As mudanças aparecem na hora, atrás do painel:

- **Vidro:** desfoque, cor do vidro, brilho das bordas, espessura, cantos
  arredondados, **bloom** (um brilho em volta dos cards e ícones) e escurecer o
  fundo.
- **Cor:** *Automática* (segue as cores do papel de parede), roxo, azul, ciano,
  verde, amarelo, laranja, vermelho, rosa ou neutro.
- **Apps:** tamanho dos ícones, 4 ou 5 colunas, nomes dos apps e dock.
- **Animações:** como as páginas passam (*Deslizar*, *Profundidade* ou
  *Cartas*) e o zoom da tela inicial quando você volta de um app.
- **Voltar ao visual original** desfaz tudo.

## Papel de parede

Segure o fundo → **Papel de parede**:

- **Do celular:** usa o mesmo papel de parede do sistema e acompanha quando
  você troca. Para ler a imagem, o Android pede uma permissão: no Android 13 ou
  mais novo é *Acesso a todos os arquivos* (o launcher abre a tela certa, é só
  ligar o Glass Launcher e voltar); do 8.1 ao 12 é a permissão de
  *Armazenamento* (ou *Arquivos e mídia*). Papéis de parede animados não podem
  ser lidos; nesse caso o launcher usa a imagem parada.
- **Escolher da galeria:** qualquer foto sua.
- **Original:** o fundo roxo de vidro.
- **Usar também no sistema:** aplica a imagem escolhida no celular e na tela de
  bloqueio.

## Música (Spotify, YouTube Music, Deezer…)

O card de música mostra o que está tocando usando o *acesso às notificações*.
Como o app não vem da Play Store, no Android 13 ou mais novo essa opção fica
bloqueada ("configuração restrita") até você liberar. Toque no card de música
(ou em **Configurações → Controle de música**) e siga os dois passos:

1. **Permitir configurações restritas:** abre *Informações do app*; toque em
   **⋮** (canto de cima) → **Permitir configurações restritas**.
2. **Ativar o acesso às notificações:** ligue o Glass Launcher na lista e
   confirme.

Depois é só dar play no Spotify. Os botões ▶ ⏭ ⏮ do card funcionam mesmo sem
o acesso.

## Desempenho (120 Hz)

O launcher pede a taxa de atualização mais alta da tela (120 Hz, 144 Hz…).
Em **Configurações → Desempenho** dá para desligar isso (economiza bateria) e
ligar **Mostrar FPS**, um contador de quadros no canto da tela para conferir
no seu celular. O desfoque é calculado uma vez só, quando o papel de parede
muda, então não pesa enquanto você usa; o efeito mais pesado é o **bloom**, que
pode ser desligado em *Aparência*. A gaveta de apps fica pronta em segundo
plano logo depois que o launcher abre, com os ícones já carregados: ela abre
na hora, acompanha o dedo e rola sem recriar nada.

## Permissões (todas opcionais)

| Permissão | Para quê |
|---|---|
| Localização | Clima da cidade onde você está. Sem ela, usa a cidade escolhida nas configurações (padrão: Itapetininga). |
| Agenda | Próximo evento no relógio e o widget de agenda. |
| Acesso a notificações | Card de música: ver o que está tocando e controlar Spotify, YouTube Music, Deezer etc. |
| Acesso a todos os arquivos (Android 13+) ou Armazenamento (8.1 a 12) | Usar o papel de parede do celular por trás do vidro. |

## Atualizações

Cada alteração enviada ao GitHub dispara o **GitHub Actions**
(`.github/workflows/build.yml`), que compila um APK assinado e publica uma
nova versão em **Releases** (1.0.1, 1.0.2, …). Para atualizar, segure o fundo
da tela → **Configurações → Baixar atualização** e instale por cima: os apps,
o layout e as configurações são mantidos, porque todo APK é assinado com a
mesma chave.

## Para desenvolver

- APK: `./gradlew assembleRelease` → `app/build/outputs/apk/release/`
- Testes e capturas de tela (Robolectric + Roborazzi, com dados iguais aos da
  imagem de referência): `./gradlew recordRoborazziDebug` → `app/screenshots/`.
  Inclui testes do layout da tela inicial, das cores do papel de parede e dos
  fluxos do app (menu, adicionar widget, redimensionar e arrastar apps e
  widgets com um dedo simulado).
- Papel de parede padrão: `python3 tools/wallpaper/generate_wallpaper.py`
  (precisa de `numpy` e `Pillow`)
- Assinatura: `keystore/glass-launcher.jks` (alias e senhas `glasslauncher`).
  A chave fica no repositório, que é privado, para que todo APK gerado pelo CI
  instale por cima do anterior. Se o repositório for tornado público, gere uma
  chave nova e passe-a para o CI por *GitHub Secrets*.

Feito em Kotlin com Jetpack Compose.
