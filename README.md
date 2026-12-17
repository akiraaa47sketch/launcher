# Glass Launcher

Launcher de tela inicial para Android com efeito de vidro (glassmorphism):
relógio, clima, bateria, música (com a letra acompanhando), timer, água,
pesquisa do Google, agenda, previsão, notas, widgets de outros apps, apps em blocos de vidro e dock. Apps e widgets mudam de
lugar arrastando com o dedo, dá para redimensionar e trocar tudo, e o vidro se
ajusta a qualquer papel de parede. A gaveta organiza os apps em pastas por
categoria (como a Biblioteca de Apps do iPhone), os botões de volume mostram
uma barra de vidro no estilo do iPhone e uma ilha preta em volta da câmera
mostra a música, as chamadas e os timers por cima de qualquer app. Funciona no
Android 8.0 ou mais novo.

![Tela inicial, gaveta de apps e menu de app](docs/preview.jpg)

![Biblioteca de apps, pasta aberta, lista de A a Z e a barra de volume](docs/preview-library.jpg)

![Editando a tela inicial, ajustes do vidro, outro papel de parede e mais widgets](docs/preview-customize.jpg)

![Arrastando um app, páginas passando como cartas e as opções de animação](docs/preview-drag.jpg)

![A ilha em volta da câmera: música aberta, chamada tocando e os modos pequenos (música, chamada, timer, GPS, carregando e fones)](docs/preview-island.jpg)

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
| Deslizar para cima (ou botão ⋮⋮⋮ da gaveta) | Gaveta com todos os apps em pastas e a busca (ela acompanha o dedo) |
| Deslizar para baixo | Abre a **central de controle** com as notificações (ou a barra do Android, em Configurações) |
| Deslizar para os lados | Outras páginas |
| Tocar duas vezes rápido no fundo | **Bloqueia o celular** (apaga a tela, como o botão de ligar; veja abaixo) |
| Tocar e segurar o fundo | Menu: editar, adicionar widget, papel de parede, aparência, configurações |
| Tocar e segurar um widget | Entra no modo de edição com esse widget escolhido |
| Tocar e segurar um app | Trocar, remover, editar a tela, informações do app, desinstalar |
| Segurar e arrastar um app ou widget | Muda de lugar (veja abaixo) |
| Tocar num espaço vazio (+) | Escolher um app para aquele lugar |
| Botão Início | Fecha o que estiver aberto e volta para a primeira página |
| Botões de volume | Barra de volume de vidro no lado da tela (arraste nela para ajustar) |

Os cards também respondem ao toque: relógio → alarmes,
clima → previsão completa, linha de eventos → agenda, bateria → uso da bateria, música → abre o player
(com tocar/pausar, anterior, próxima, aleatório e saída de áudio), Google →
pesquisa, microfone → pesquisa por voz, câmera colorida → Google Lens.

**Dois toques para bloquear** vem ligado e fica em **Configurações → Tela
inicial**. O Android só deixa um app apagar a tela pelo serviço de
acessibilidade do launcher (o mesmo da barra de volume em todos os apps,
**Glass Launcher: volume e ilha**), e só do Android 9 em diante: se ele estiver
desligado, os dois toques avisam e abrem o passo a passo para ligá-lo. Depois
de bloquear assim, a digital e o rosto continuam desbloqueando normalmente.

Os widgets são animados: quando a música muda (ou você toca em ⏭ / ⏮), a capa
e o título deslizam para a próxima; a capa "respira" ao pausar e tocar; no
relógio, no clima e na bateria só os números que mudam rolam; o arco da
bateria enche; os ponteiros do relógio analógico andam; e todo widget afunda
um pouco quando tocado.

## Gaveta de apps (Biblioteca)

Deslizando para cima, os apps aparecem em **pastas de vidro por categoria**,
duas por linha, como a Biblioteca de Apps do iPhone:

- **Sugestões** (os apps que você mais abre ultimamente) e **Adições
  Recentes** (os últimos instalados) vêm primeiro; depois Social,
  Entretenimento, Produtividade e Finanças, Utilitários, Jogos e as outras,
  das que você mais usa para as que menos usa.
- Cada pasta mostra três apps grandes, que abrem com um toque, e um canto com
  mais quatro pequenos: toque nele para **abrir a pasta** inteira, que cresce
  a partir do card.
- Toque na barra **Biblioteca de Apps** para ver a **lista de A a Z**, com o
  índice de letras do lado (arraste o dedo nele para pular), ou digite para
  buscar. **Cancelar** (ou voltar) fecha a lista.
- Segure um app para o menu ou arraste-o para a tela inicial.
- **Organizar as pastas do seu jeito:** segure uma pasta (no nome ou no vidro,
  fora dos ícones) e arraste-a para outro lugar; as outras abrem espaço e a
  lista rola sozinha quando o dedo chega perto da borda. Enquanto organiza, as
  pastas balançam e basta um toque curto para pegar outra. **Concluído** (ou
  voltar) termina; **Automática** desfaz e volta à ordem por uso. A ordem
  fica guardada, e uma categoria nova aparece no fim. Também dá para começar
  por **Aparência → Apps → Organizar pastas** ou pelo menu de um app da
  gaveta → **Organizar pastas**.
- Prefere a gaveta antiga, com todos os apps numa grade? Em **Aparência →
  Apps → Gaveta de apps**, escolha **Grade**.

## Botão da gaveta

O botão ⋮⋮⋮ funciona como um app: segure e arraste para qualquer lugar da tela
inicial ou do dock. Para tirá-lo, arraste até **Remover** (ou desligue em
**Configurações → Tela inicial → Botão da gaveta**); a gaveta continua abrindo
deslizando para cima. Para trazer de volta, ligue a mesma opção.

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

## Pastas na tela inicial

Arraste um app e **pare em cima de outro** por um instante: o outro ganha um
fundo de vidro e, ao soltar, os dois viram uma **pasta** (com um nome como
*Social* ou *Jogos* tirado do tipo dos apps). Solte mais apps em cima da pasta
para colocá-los dentro; dá para fazer pastas no dock também.

- **Toque** na pasta para abri-la: ela cresce a partir do ícone. O **nome** no
  alto se edita ali mesmo. Toque fora para fechar.
- Dentro dela, **segure um app** para arrastá-lo para fora, ou use **Tirar da
  pasta**. Com um app só, a pasta vira aquele app.
- **Segure a pasta** para **Renomear pasta**, **Desfazer pasta** (os apps
  voltam para a tela) ou **Remover daqui** (os apps continuam na gaveta).

## Marcas de notificação

Os apps com notificações ganham uma **bolinha vermelha** no canto do ícone (a
pasta soma as dos seus apps). Em **Aparência → Marcas de notificação nos
ícones** dá para trocar por **Número** (quantas notificações; 99+ quando passa
disso) ou desligar. Elas usam o mesmo **acesso às notificações** do card de
música e respeitam os apps em que você desligou as marcas nas configurações do
Android.

## Central de controle e notificações

Deslize para baixo em qualquer lugar da tela inicial: a central desce de vidro
por cima de tudo (o fundo fica desfocado e escurecido), acompanhando o dedo.
O quanto ela é transparente fica em **Aparência → Transparência →
Notificações e central** (veja abaixo).

- **Botões rápidos:** Wi‑Fi, dados móveis, Bluetooth, modo avião, lanterna,
  Não perturbe, som (som → vibrar → silencioso) e rotação automática.
  **Segure** um botão para abrir a página dele nas configurações do Android. O
  Android não deixa apps ligarem Wi‑Fi, dados, Bluetooth e modo avião sozinhos
  (desde o Android 10), então esses abrem o painel do sistema.
- **Brilho** (com o **A** de brilho automático) e **volume** da mídia. Brilho e
  rotação pedem, uma vez, a permissão *Modificar configurações do sistema*.
- A **música** que está tocando, com ⏮ ⏯ ⏭.
- As **notificações**: toque para abrir, deslize para o lado para limpar, ou
  **Limpar tudo**. Precisa do acesso a notificações (o mesmo do card de música).
- **Barra do Android** abre a barra de notificações do sistema.

Para fechar: deslize para cima (ou puxe a alça de baixo), toque num espaço
vazio, ou aperte Voltar/Início. Em **Configurações → Tela inicial → Puxar para
baixo** dá para voltar a abrir a barra do Android em vez da central.

### Central completa (puxe de novo)

Com as notificações abertas, **puxe para baixo mais uma vez**: a central de
controle completa desce por cima, como a do iPhone. As notificações afundam e
desfocam atrás, e os módulos chegam um depois do outro, com uma mola. Ela tem:

- **Conexões** num bloco só: modo avião, dados, Wi‑Fi e Bluetooth.
- A **música** tocando, nas cores da capa, com ⏮ ⏯ ⏭.
- **Rotação**, **Som** e **Não perturbe**.
- **Brilho** e **volume** em barras altas (segure o brilho para ligar o
  automático; elas esticam como borracha nas pontas).
- Atalhos: **lanterna, calculadora, câmera, alarmes, captura de tela,
  localização, economia de bateria e espelhar tela**.
- Um **timer**: arraste para o lado para escolher os minutos (o celular vibra a
  cada um) e toque no ▶; o alarme é o do app Relógio.
- A **bateria**, e botões para **bloquear**, **desligar** (o menu do botão
  liga/desliga) e as configurações. Captura de tela, bloquear e desligar usam o
  acesso de acessibilidade (o mesmo da ilha e do volume).

Para voltar às notificações, deslize para cima, toque num espaço vazio ou em
**Notificações**.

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

Widgets do próprio launcher: relógio, clima, bateria, música, **player de
música**, **letra da música** e **álbuns (Spotify)** (veja abaixo), pesquisa, relógio analógico,
**relógio digital** (com fonte, tamanho e cor à sua escolha, veja abaixo),
**timer**, **água**, agenda da semana, previsão dos próximos dias, nota (um
lembrete escrito por você), espaço vazio e linhas de apps. Em **De outros
apps** aparecem os widgets dos apps instalados (Spotify, Google, Agenda…):
eles ganham um fundo de vidro (o botão **vidro** do modo de edição tira esse
fundo, para widgets que já têm o próprio) e também podem ser redimensionados.

### Estilo de cada widget

Todo widget do launcher (menos o espaço vazio) tem o seu **estilo**: no modo
de edição, escolha o widget e toque em **estilo** na barra de baixo. Uma
prévia do widget fica no alto da folha e muda na hora:

- a **cor**: a do tema ou roxo, azul, ciano, verde, amarelo, laranja,
  vermelho, rosa e neutro (o vidro, os anéis, o desenho do clima, os textos,
  tudo segue a cor);
- a **fonte** (as mesmas sete do relógio digital) e o **peso**, de fino a
  grosso (ou como o widget foi desenhado);
- a **cor dos números** (horas, temperatura, bateria, timer, copos…);
- o **tamanho do texto** da nota e da agenda;
- **o que aparece**: cada widget tem a sua lista, por exemplo o dia, a data e
  o evento no relógio; o desenho, a descrição, a cidade e a máxima/mínima no
  clima; o ponteiro dos **segundos** e os **números** no relógio analógico; o
  logo, o microfone e o Lens na pesquisa; a capa colorindo o fundo nos
  players;
- o **vidro**: com ou sem cartão de vidro (sem ele, o widget fica direto no
  papel de parede, com uma sombra leve nos textos) e a **transparência** só
  desse widget, ou igual à da tela inicial.

**Voltar ao original** desfaz tudo. O relógio digital tem a sua própria folha,
com ainda mais opções (veja abaixo).

### Relógio digital

No modo de edição, escolha o relógio digital e toque em **estilo** na barra de
baixo. Dá para mudar, vendo o relógio mudar na hora:

- a **fonte**: *Clássica*, *Redonda*, *Serifa*, *Alta*, *Mono*, *Futurista* ou
  *Estêncil*;
- o **peso** (de bem fino a bem grosso), o **tamanho** e o **esticar** (os
  números ficam altos e estreitos, como o relógio da tela de bloqueio do
  iPhone; deixe a linha do widget mais alta para aproveitar);
- a **cor**: lavanda, branco, pôr do sol, oceano, menta, ouro ou rosa;
- e se mostra os **segundos**, a **data** em cima e o **cartão de vidro** atrás.

Os números sempre cabem no widget, em qualquer fonte e tamanho.

### Timer e água

- **Timer:** gire o anel com o dedo para escolher de 1 a 60 minutos (o celular
  vibra a cada minuto) e toque no meio para começar. O anel vai esvaziando com
  o tempo que falta. O alarme é o do app Relógio, então toca mesmo com o
  launcher fechado; toque no widget enquanto ele conta para ver o timer no
  Relógio (e parar, se quiser).
- **Água:** um copo que enche a cada toque, com a água balançando e bolhas
  subindo. O **−** tira um copo, tocar na meta troca entre 6, 8, 10 e 12 copos
  (de 250 ml), e o copo começa vazio a cada dia.

### Widgets com vida

Com **Configurações → Widgets animados** ligado (vem ligado), o clima se mexe
(as nuvens passeiam, a chuva e a neve caem, o sol gira os raios, as estrelas
piscam e o raio pisca), a carga da **bateria** vira água balançando dentro do
anel (com bolhas enquanto carrega) e a água do copo balança. Eles só se mexem
com a tela inicial à vista; desligue para gastar menos bateria.

## Aparência

Segure o fundo → **Aparência**. As mudanças aparecem na hora, atrás do painel:

- **Vidro:** o **Efeito de vidro** pode ser desligado (cards e ícones com
  fundo sólido, sem desfoque nem brilho: mais leve). Ligado: desfoque, cor do
  vidro, brilho das bordas, espessura, **bloom** (um brilho em volta dos cards
  e ícones). Sempre: cantos arredondados e escurecer o fundo.
- **Transparência:** três barras, para a **tela inicial (ícones e widgets)**,
  as **notificações e a central** e a **gaveta de apps**. Para a direita fica
  mais transparente, até restarem só as bordas do vidro sobre o papel de
  parede; para a esquerda, mais sólido. No meio é o visual original.
- **Cor:** *Automática* (segue as cores do papel de parede), roxo, azul, ciano,
  verde, amarelo, laranja, vermelho, rosa ou neutro.
- **Apps:** tamanho dos ícones, 4 ou 5 colunas, a gaveta (*Biblioteca* ou
  *Grade*), nomes dos apps e dock. Os ícones com fundo próprio (WhatsApp,
  Telefone…) ficam um pouco menores e com os mesmos cantos do quadrado de vidro,
  para caber dentro dele.
- **Ícones temáticos:** os ícones numa cor só, a cor do launcher (a escolhida em
  **Cor**), como os ícones temáticos do Android. Os apps que têm um ícone de uma
  cor só (a maioria dos do Google e muitos outros) usam o deles; **Também nos
  outros apps** pinta os demais com o desenho do próprio ícone.
- **Animações:** como as páginas passam (*Deslizar*, *Profundidade* ou
  *Cartas*) e os **efeitos de tela**: como a tela inicial aparece **ao sair de
  um app** e **ao desbloquear o celular** (o efeito de desbloquear espera a
  tela de bloqueio sair de verdade antes de tocar, então a tela não fica mais
  parada no meio do efeito, embaçada) — *Zoom*, *Desfoque* (entra em foco;
  no Android 11 ou anterior vira um esmaecer), *Cascata* (os widgets e apps
  sobem um depois do outro), *Círculo* (abre do meio da tela), *Subir*,
  *Esmaecer* ou *Nenhum*. Os pontinhos das páginas acompanham o dedo.
  **Ao abrir um app**: *Mergulho* (a tela inicial cresce e desfoca, como se
  você entrasse no ícone, enquanto o app abre a partir dele), *Do ícone*,
  *Revelar* (o app se abre num retângulo a partir do ícone), *Suave* (o app
  aparece crescendo um pouco) ou *Do sistema*.
- **Voltar ao visual original** desfaz tudo.

Os menus (configurações, menu do app etc.) são de **vidro fosco**: o papel de
parede atrás fica desfocado e, no Android 12 ou mais novo, a tela inicial
também.

### Movimento

As animações usam molas, como no iPhone: começam com a velocidade do dedo e
assentam sem tremer.

- Os **painéis** sobem com uma mola. Para fechar, **puxe para baixo**: pela
  alça no topo, ou em qualquer parte quando o conteúdo já está no começo. Se
  você soltar antes, ele volta. Atrás das configurações, a tela inicial
  **recua** um pouco.
- Os **interruptores** deslizam e a bolinha estica no meio do caminho.
- A **pílula da opção escolhida** desliza de uma opção para a outra.
- As **barras de ajuste** engrossam enquanto você arrasta e deslizam até o
  valor quando você toca.
- Ao **tocar** num app ou botão, ele afunda na hora e volta com um pequeno
  quique.
- Os **apps abrem crescendo a partir do ícone**.
- **Páginas da tela inicial:** elas param numa mola macia. Com o efeito
  *Deslizar*, as linhas chegam uma depois da outra: a página que entra traz
  primeiro os widgets do topo, e a que sai leva primeiro os apps de baixo.
  Antes da primeira página e depois da última, as páginas **cedem como
  borracha** e voltam ao soltar, como no iPhone (no lugar do esticar do
  Android).
- **Rolagem da gaveta** (Biblioteca, lista A–Z e grade): no fim da lista, ela
  cede como borracha. Uma rolagem rápida que bate no começo ou no fim passa um
  pouco e **quica de volta**. Enquanto você rola, os apps mais longe do dedo
  **ficam um pouquinho para trás**, como se estivessem presos por molas, e se
  acomodam quando a lista para. Puxar para baixo no topo continua fechando a
  gaveta.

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

### Player de música

Em **Widgets → Player de música** há um player grande, da largura da tela, que
**se pinta com as cores da capa** do que está tocando: o fundo usa as cores
principais da capa (escurecidas, para o texto ficar legível) com a própria
capa desfocada por trás, e a barra, o botão ▶ e a borda usam a cor mais viva
dela. A cada música as cores mudam aos poucos; capas em preto e branco deixam
o player em tons de cinza. Ele mostra a capa grande (que encolhe um pouco na
pausa), o nome, o artista, o app que está tocando, o tempo tocado e o que
falta, e os botões aleatório, anterior, tocar/pausar, próxima e saída de
áudio. **Arraste o dedo na barra** (ou toque num ponto dela) para pular para
outra parte da música. Como os outros widgets, a altura e a largura podem ser
ajustadas no modo de edição.

No card, a música nova entra pelo lado do botão que você tocou, a barra de
progresso anda suave (e desliza quando a música muda), o ▶ vira ⏸ se
transformando, e a capa nova aparece aos poucos quando chega depois do nome.

### Letra da música

Em **Widgets → Letra da música** há um player com a **letra acompanhando a
música**, nas cores da capa: a linha cantada fica em destaque e **se acende da
esquerda para a direita**, as já cantadas apagam, a letra rola sozinha e, nas
pausas, três pontinhos vão se enchendo até a próxima linha. **Toque numa
linha** para pular a música até ela. Letras sem os tempos de cada linha rolam
junto com a música.

As letras vêm do [LRCLIB](https://lrclib.net), um banco de letras aberto. Por
isso a busca **vem desligada**: o widget explica o que será enviado e só busca
depois que você toca nele (ou liga **Configurações → Letras das músicas**).
Só o nome da música, o do artista e a duração são enviados, e só enquanto há
um widget de letra na tela inicial. Cada letra encontrada (ou não) fica
guardada no celular, então uma música é buscada uma vez só.

### Álbuns (Spotify)

Em **Widgets → Álbuns (Spotify)** há um player completo com uma prateleira de
álbuns e playlists: **toque num álbum e ele começa a tocar**. O widget tem:

- a capa, a música, o artista e o álbum, nas cores da capa (como o player);
- a barra para **escolher o minuto** (arraste ou toque num ponto);
- aleatório, **voltar 15 s**, anterior, **tocar/pausar**, próxima, **avançar
  15 s** e **repetir** (tudo / esta música / desligado);
- os botões do próprio app (curtir e outros, quando o app oferece) e a saída de
  áudio;
- as abas **Álbuns** (a prateleira; o que está tocando fica marcado) e **A
  seguir** (a fila do app: toque numa música para pular até ela);
- o **+**, que abre a lista de álbuns.

**Como pôr álbuns na prateleira:**

1. No Spotify, abra o álbum ou a playlist → **⋯** → **Compartilhar** →
   **Copiar link**, e no widget toque em **+** → **Colar o link copiado**; ou
2. em **Compartilhar**, escolha **Widget de álbuns** (o Glass Launcher aparece
   na lista de apps); ou
3. com um álbum tocando, toque em **+** → **Guardar este álbum**.

Os álbuns que você ouve também aparecem sozinhos no fim da prateleira, como
*ouvidos há pouco* (os 12 últimos), até você guardá-los ou esquecê-los. Na
lista dá para mudar a ordem e tirar álbuns.

O nome e a capa de um link vêm do oEmbed público do Spotify
(`open.spotify.com/oembed`): só o link é enviado, sem conta nem login. Para
tocar, o launcher pede o álbum ao Spotify pelo controle de mídia (o mesmo do
card de música, por isso precisa do *acesso às notificações*); se o Spotify
estiver fechado ou não atender, ele abre o Spotify já no álbum. Limitações: o
Spotify não documenta esse pedido, então em alguns celulares ou versões ele
pode abrir o app em vez de tocar direto, ou começar no modo aleatório; e a
aba **A seguir** só aparece quando o app informa a fila.

## Volume estilo iPhone

Na tela inicial, os botões de volume mostram uma **barra de vidro** no lado da
tela, perto dos botões, como no iPhone: ela enche de baixo para cima conforme
o volume, estica um pouco quando você passa do máximo ou do mínimo, e dá para
**arrastar o dedo nela** para ajustar. Ela some sozinha. Em **Configurações →
Volume** você escolhe o lado (esquerda ou direita) e a **cor da barra**
(*Branco*, *Cor do tema* ou azul, ciano, verde, amarelo, laranja, vermelho, rosa
e roxo), ou desliga para voltar à barra do sistema.

Com o som saindo num **fone ou caixa Bluetooth**, o alto-falante embaixo da
barra vira o **símbolo do Bluetooth**. Na tela inicial, um balão de vidro sai
de trás da barra com o **nome do aparelho** (ex.: *Galaxy Buds2 Pro*). Por cima
dos outros apps aparece só o símbolo, para a barra não atrapalhar os toques.

O botão **•••** embaixo da barra abre os **outros volumes**: **toque**,
**notificações**, **alarme** e **chamadas**, cada um com sua barrinha para
arrastar. Toque fora para fechar. (Com o *Não perturbe* ligado, o Android pode
não deixar mudar o toque e as notificações.)

**Segurar o botão** de volume muda o volume continuamente, como no sistema.

**Em todos os apps:** para a barra aparecer por cima de qualquer app, o
Android pede um serviço de acessibilidade, que só vê os botões de volume e
qual app está aberto (nada do que aparece na tela). Em **Configurações →
Volume → Em todos os apps**, siga os passos:

1. Abra **Acessibilidade**, toque em **Glass Launcher: volume e ilha** (às
   vezes dentro de *Apps instalados*) e ligue.
2. Se aparecer **configuração restrita** (app instalado fora da Play Store,
   Android 13 ou mais novo), abra *Informações do app*, toque em **⋮** →
   **Permitir configurações restritas** e volte ao passo 1.

Durante chamadas, com a tela apagada, em apps de câmera e despertador (onde os
botões tiram foto ou adiam o alarme) e quando a música toca em outro aparelho
(Spotify Connect, Chromecast), os botões continuam com a função normal.

## Ilha (estilo iPhone)

Uma **ilha preta em volta da câmera da frente**, por cima de qualquer app,
como a do iPhone. Ela fica pequena mostrando o que está acontecendo e se
transforma com uma animação de mola:

- **Música:** a capa do álbum de um lado e barrinhas dançando do outro. Depois
  de pausar, ela fica alguns segundos e volta para dentro da câmera.
- **Chamadas:** quando o celular toca, a ilha abre sozinha com o nome de quem
  liga e os botões **Recusar** e **Atender**. Durante a chamada, mostra o tempo
  correndo.
- **Timers e cronômetros** (do app Relógio e de outros), com o tempo contando, e
  **GPS** (Google Maps, Waze) com a próxima curva.
- **Avisos rápidos:** ao ligar o carregador (**Carregando 76%**), ao mudar para
  silencioso ou vibrar e ao conectar fones Bluetooth ou com fio.
- **Notificações:** uma mensagem que chega desce da câmera com a foto, o nome e
  o começo do texto. **Toque** para abrir e ler tudo, com os botões dela (como
  *Marcar como lida*), **Responder** (escreva a resposta ali mesmo, sem sair do
  app em que você está) e **Limpar**. Puxe para cima para dispensar; ela
  continua na barra de notificações.

**Toque** na ilha para abrir a versão grande (na música: capa, barra de
progresso, ⏮ ⏯ ⏭ e escolher onde tocar); dentro dela, toque na capa ou no nome
para ir ao app. **Puxe para cima** ou toque fora para fechar. Ela some com a
tela apagada e com o celular deitado (vídeos e jogos). A janela da ilha tem
sempre a mesma largura, então ela abre e fecha sem pular para os lados.

**Movimento da ilha:** ela segue o dedo como borracha. Puxada para baixo, ela
estica (mais alta e um pouco mais larga); puxada para cima, encolhe. Ao soltar,
ela volta com um quique ou continua direto para o que o gesto abriu. Ao abrir,
ela primeiro se alarga e depois desce. Ao fechar, ela primeiro sobe e depois
estreita. Ela sai da câmera com um "pop", e o conteúdo novo entra em foco (no
Android 12 ou mais novo, com desfoque) enquanto o antigo se desfaz.

**Configurações → Ilha** tem uma página só dela:

- ligar ou desligar a ilha; o que o **toque** faz (*Abre a ilha* ou *Abre o
  app*);
- o que ela mostra: música; chamadas, timers e GPS; carregador; modo
  silencioso; fones;
- **notificações**: ligar ou desligar, por quanto tempo ficam (2 a 15
  segundos), se mostram o conteúdo com o celular bloqueado (desligado: só
  "Nova notificação") e **Esconder o pop-up do Android** (veja abaixo);
- aparência: a **posição** (mais para baixo ou para cima da câmera) e o
  **tamanho** (altura) da ilha, a cor das barrinhas da música (*da capa*, *do
  tema* ou *branco*), um **contorno colorido** em volta da ilha e **vibrar ao
  abrir**.

**Esconder o pop-up do Android:** sem isso, uma notificação aparece na ilha e
também no pop-up do próprio Android, um em cima do outro. O Android só deixa um
app esconder esse pop-up com uma permissão dada uma vez pelo computador: ligue
a *Depuração USB* (Opções do desenvolvedor), conecte o celular e rode

```bash
adb shell pm grant io.github.akiraaa47sketch.launcher android.permission.WRITE_SECURE_SETTINGS
```

(o botão na página da ilha copia o comando). Depois disso o pop-up some só
enquanto a ilha mostra as notificações (tela em pé, ilha ligada) e volta sozinho
quando ela não mostra (celular deitado, ilha ou opção desligada). Sem a
permissão, dá para desligar o pop-up app por app nas configurações de
notificação do Android.

Ela usa o mesmo acesso de acessibilidade do volume (passos acima, em
**Configurações → Ilha → Ligar a ilha**). Música, chamadas, timers e
notificações vêm das notificações, então precisam também do **acesso a
notificações** (o mesmo do card de música).

Ela se encaixa no furo da câmera quando ele fica no meio, em cima; em celulares
com a câmera no canto (ou sem furo), a ilha fica no meio da barra de status.

## Desempenho (120 Hz)

O launcher pede a taxa de atualização mais alta da tela (120 Hz, 144 Hz…).
Em **Configurações → Desempenho** dá para desligar isso (economiza bateria) e
ligar **Mostrar FPS**, um contador de quadros no canto da tela para conferir
no seu celular. O desfoque é calculado uma vez só, quando o papel de parede
muda, então não pesa enquanto você usa; o efeito mais pesado é o **bloom**, que
pode ser desligado em *Aparência*. A gaveta de apps fica pronta em segundo
plano logo depois que o launcher abre, com os ícones já carregados: ela abre
na hora, acompanha o dedo e rola sem recriar nada. A gaveta segue o dedo pela
posição na tela (sem tremer quando ela mesma se move), a animação começa no
mesmo quadro em que você solta, com a velocidade do dedo, e as molas são
macias e só param quando não há mais nada a mexer. A parte da tela inicial
coberta pela gaveta não é desenhada, e no Android 15 o launcher também avisa o
sistema para manter os 120 Hz durante as animações.

## Permissões (todas opcionais)

| Permissão | Para quê |
|---|---|
| Localização | Clima da cidade onde você está. Sem ela, usa a cidade escolhida nas configurações (padrão: Itapetininga). |
| Agenda | Próximo evento no relógio e o widget de agenda. |
| Acesso a notificações | Card de música, players, widget de álbuns e ilha: ver o que está tocando (Spotify, YouTube Music, Deezer etc.) e pedir um álbum, chamadas, timers e GPS. |
| Acesso a todos os arquivos (Android 13+) ou Armazenamento (8.1 a 12) | Usar o papel de parede do celular por trás do vidro. |
| Acessibilidade (Glass Launcher: volume e ilha) | Barra de volume e ilha por cima dos outros apps, e bloquear o celular com dois toques. Na tela inicial a barra de volume funciona sem isso. |
| Modificar configurações do sistema | Brilho e rotação automática na central de controle. |
| Definir alarmes (concedida ao instalar) | Começar o timer do app Relógio pelo widget e pela central, sem abrir o Relógio. |
| Acesso ao Não perturbe | O botão Não perturbe da central (com o acesso a notificações ele já funciona). |
| `WRITE_SECURE_SETTINGS` (dada pelo computador, com adb) | Esconder o pop-up do Android enquanto a ilha mostra as notificações. |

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
  Inclui testes do layout da tela inicial, das cores do papel de parede, das
  categorias e da ordem das pastas da gaveta, das cores tiradas das capas, do
  volume, das letras (leitura do formato LRC, escolha da gravação certa e o
  que fica guardado, com um LRCLIB de mentira), do estilo dos widgets, dos
  links do Spotify e da prateleira de álbuns (com um oEmbed de mentira) e dos fluxos do app (menu, adicionar widget,
  redimensionar e arrastar apps e widgets com um dedo simulado, pastas e busca
  da gaveta, teclas de volume).
- Papel de parede padrão: `python3 tools/wallpaper/generate_wallpaper.py`
  (precisa de `numpy` e `Pillow`)
- Fontes do relógio digital (Nunito, Playfair Display, Oswald, JetBrains Mono,
  Orbitron e Big Shoulders Stencil): licença SIL Open Font License 1.1, com o
  texto de cada uma em `app/src/main/assets/licenses/` (vai junto no APK).
  Nunito, Oswald, JetBrains Mono e Big Shoulders foram reduzidas aos
  caracteres usados; Playfair Display e Orbitron estão como vieram.
- Assinatura: `keystore/glass-launcher.jks` (alias e senhas `glasslauncher`).
  A chave fica no repositório, que é privado, para que todo APK gerado pelo CI
  instale por cima do anterior. Se o repositório for tornado público, gere uma
  chave nova e passe-a para o CI por *GitHub Secrets*.

Feito em Kotlin com Jetpack Compose.
