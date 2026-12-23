# CasinoPlugin

Plugin de tragamonedas para Paper 26.3 o superior (Java 25).

## Compilar en GitHub
1. Crea un repositorio y sube **todo** el contenido de esta carpeta (incluida `.github`).
2. Entra en la pestana **Actions**, abre la ejecucion "Compilar" y descarga **CasinoPlugin**.
3. Dentro estan `CasinoPlugin-1.0.0.jar` y `Casino-resourcepack.zip`.

## Instalar
- El `.jar` va en la carpeta `plugins/` del servidor.
- El zip va en `resourcepacks/` del juego (o pon su enlace directo en `config.yml`).

## Comandos (solo operadores)
| Comando | Que hace |
|---|---|
| `/casino menu` | Editar premios, probabilidades, cantidades y costo |
| `/casino maquina` | Coloca una maquina delante de ti |
| `/casino estatua [nombre]` | Coloca una estatua de tradeos |
| `/casino tradeos [nombre]` | Edita los tradeos de una estatua |
| `/casino crafteos` | Crea y edita crafteos propios |
| `/casino quitar` | Quita la maquina o estatua mas cercana |
| `/casino moneda [jugador] [cantidad]` | Entrega monedas |
| `/casino recargar` | Vuelve a leer los archivos |

Para jugar: clic derecho en la maquina con la moneda en la mano.

## Modelos
`modelos/` tiene los `.bbmodel`. Si los editas: `python3 tools/convertir.py`
(`tools/crear_moneda.py` regenera la moneda original y pisa tus cambios en ella).

## Editar tradeos y crafteos
Las casillas solo guardan una copia: toma un objeto de tu inventario y haz clic en la casilla
(se copia con la cantidad que lleves en la mano). Clic con la mano vacia para borrarla.

- Tradeos: cada fila tiene dos. Orden: pago 1, pago 2 (opcional), flecha, lo que recibe.
- Crafteos: se fabrican en una mesa de crafteo normal. Cada casilla gasta 1 objeto.
