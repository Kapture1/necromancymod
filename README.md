# Necromancy (Minecraft 1.20.1, Forge 47.4.0)

Versao 0.3.0. Os icones das partes mostram a propria parte do mob em 3D.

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
- Lacaio: clique com a mao vazia senta/levanta; carne podre cura.
- Arma: clique com o item para entregar (precisa de braco direito); Shift + mao vazia pega de volta.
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

## Ajustes

`config/necromancy-common.toml`: chance de drop, bonus de Pilhagem e limite de lacaios (3).
Novos mobs: uma linha em `Anatomy.java`.
