# Necromancy (Minecraft 1.20.1, Forge 47.4.0)

Versao 0.5.0. Os icones das partes mostram a propria parte do mob em 3D.

## Gerar o .jar

No computador (precisa do JDK 17 e internet; a primeira vez demora):

    gradlew.bat build        (Windows)
    ./gradlew build          (Linux e Mac)

O mod sai em `build/libs/`. Para testar direto: `gradlew runClient`.

Sem instalar nada: envie esta pasta para um repositorio no GitHub. A aba **Actions**
compila sozinha e o jar fica em *Artifacts*.

Se der erro, copie a mensagem (a primeira linha com `error:`) e mande de volta.

## Como jogar

- Altar: osso, frasco, osso / 3 pedregulhos / pedregulho, vazio, pedregulho.
- Partes: matar mobs (10% por parte, +1% por nivel de Pilhagem).
- Sangue: frasco de vidro na segunda mao e bater em qualquer criatura.
- No altar: cabeca, torso, pernas e sangue (bracos opcionais), nome opcional, depois **Reanimar**.
- A etiqueta (name tag) tambem renomeia o lacaio.
- As pernas sao um item so, com todas as patas do mob.
- Lacaio: mao vazia alterna Seguir/Parado (ou monta, se tiver sela); Shift + mao vazia abre a tela; carne podre cura.
- Item na mao do jogador: entrega arma, armadura ou sela. A armadura protege mas ainda nao aparece.
- Cajado (caveira ou Cabeca de Esqueleto + 2 gravetos, na vertical): chama os lacaios e muda modos.
- Cajado, botao esquerdo mirando em um mob (ate 32 blocos): os lacaios atacam.
- Grimorio (livro e osso): registra cada parte que voce ja teve, com atributos e habilidade.
- A cabeca define o som do lacaio.
- Qualquer parte de bruxa: cura o dono quando ele toma dano. Braco de evoker: chama 2 vex aliados.
- Lacaio morto: 10% de chance de soltar uma das partes usadas.
- Foice de Almas (3 ferros e 2 gravetos, formato de picareta torta): matar pode soltar almas (25%).
- Almas no altar: por alma, +1 vida, dano, armadura, dureza e visao; +1% velocidade e resistencia; +0,1 empurrao.
- Atributos: sao os do mob de origem. Vale o braco mais forte. A velocidade vai de 0,1 a 0,35.

## Habilidades

| Parte de | Efeito |
| --- | --- |
| Cabeca de esqueleto, stray, pillager, ilusionista | Atira flechas (stray: lentidao) |
| Cabeca de blaze, ghast | Bolas de fogo pequenas |
| Cabeca de snow golem | Bolas de neve |
| Cabeca de enderman | Teleporta ate o alvo |
| Cabeca de aranha de caverna, abelha | Veneno |
| Cabeca de wither skeleton / husk | Wither / fome |
| Torso de mob imune a fogo | Imune a fogo |
| Torso de mob aquatico | Nao se afoga |
| Perna de aranha | Escala paredes |
| Perna de galinha, papagaio | Cai devagar, sem dano de queda |

Novas na 0.4.0: cabeca de creeper (explosao) e warden (ataque sonico), bracos de iron golem
(joga para cima), pernas de coelho/sapo (salto) e de cavalo/burro/mula/camelo (montaria).

## Ajustes

`config/necromancy-common.toml`: chance de drop, bonus de Pilhagem e limite de lacaios (3).
Novos mobs: uma linha em `Anatomy.java`.
