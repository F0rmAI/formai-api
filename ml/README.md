# Clasificador de máquinas

Python 3.13. Todas las dependencias se instalan en `ml/.venv`:

```bash
python3.13 -m venv ml/.venv
ml/.venv/bin/python -m pip install -r ml/requirements.txt
```

El dataset privado tiene esta estructura; ningún dataset ni modelo entrenado se versiona:

```text
<data>/machines.json                 # {"slug": "Nombre mostrado"}
<data>/train/<slug>/*.jpg
<data>/val/<slug>/*.jpg
<data>/test/<slug>/*.jpg
```

Las tres particiones deben tener las mismas clases y al menos una imagen por clase. Separar
las marcas del test antes de entrenar y eliminar duplicados entre particiones. Las fotos
requieren autorización para su uso. Este repositorio no contiene fotos reales de clientes.

Reentrenar, evaluar y exportar con un comando (NFR-018):

```bash
ml/.venv/bin/python ml/train.py --data <data> --out models/v1
```

`--arch small|large` elige MobileNetV3-Small (por defecto, pesos ImageNet V1) o Large (V2).
`--label-smoothing` acepta un valor entre 0 y 1 (por defecto 0, conserva la pérdida anterior).
Ejemplo: `--arch large --label-smoothing 0.1`. Ambas variantes conservan los cuatro archivos
de salida y el contrato ONNX; `params.json` registra la arquitectura y el suavizado.
Los pesos ImageNet se descargan en el primer entrenamiento real. Entrena la cabeza
8 épocas a 1e-3 y ajusta todo el modelo 12 épocas a 1e-4, con AdamW, batch 32 y seed 42.
Selecciona MPS, CUDA o CPU. La semilla fija reduce variación; no garantiza resultados idénticos
entre dispositivos. No se ejecuta entrenamiento como parte de las pruebas de Java.

Produce `model.onnx`, `labels.json`, `metrics.json` y `params.json`. Las etiquetas son los nombres
de `machines.json` en el orden alfabético de carpetas, nunca los slugs. El contrato ONNX es
`image`: float32 RGB `[1,3,224,224]`, valores 0–255; `probabilities`: `[1,n]`. La normalización y
softmax están dentro del grafo. Java y Python redimensionan a 224×224 con interpolación bilineal.
Las métricas top1/top3 y por clase son porcentajes del test reservado; no datos de entrenamiento.

```bash
ml/.venv/bin/python ml/predict.py --model models/v1 --photo <foto.jpg>
```

Mide inferencia CPU después del calentamiento, sin carga de sesión ni lectura de archivo.
Antes de activar una versión: top1 ≥85 %, top3 ≥95 %, cada clase ≥80 %, tamaño ≤20 MB e
inferencia ≤500 ms. La API exige las dos métricas globales para activar y un umbral `(0,1]`.
El modelo único tiene UUID `00000000-0000-0000-0000-000000000001`, umbral inicial 0.70;
las versiones se leen de `${FORMAI_RECOGNITION_MODELS_DIR}/vN/` (por defecto `var/models/vN`).
Copiar juntos el grafo y sus etiquetas antes de activar. Si faltan o son inválidos, la inferencia
responde 503 y la selección manual sigue disponible.

Fixture reproducible para Java (grafo sintético sensible a los canales RGB, sin entrenamiento):

```bash
ml/.venv/bin/python ml/generate_test_fixture.py
```

La evaluación del modelo real, la recolección del dataset y el E2E corresponden a las fases A,
C y D del plan, fuera de esta implementación.

Pruebas sin red (imágenes sintéticas, pesos iniciales aleatorios):

```bash
ml/.venv/bin/python -m unittest discover -s ml -p test_train.py
```

Cubren opciones inválidas, ambas arquitecturas, entrenamiento corto, tamaño y paridad ONNX.
No prueban precisión real. Los mínimos de activación de la API se configuran con
`FORMAI_RECOGNITION_MIN_TOP1` / `FORMAI_RECOGNITION_MIN_TOP3` (85/95 por defecto).
