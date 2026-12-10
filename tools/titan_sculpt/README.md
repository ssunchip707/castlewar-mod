# 거인 모델 도구 (v2: 조각 → 블럭 → 애니메 명암)

1. `<id>.py` 에서 매끈한 도형(타원체/둥근 기둥)을 부드럽게 이어 붙여 몸을 조각한다 (`sculpt.py`).
2. 0.5px 격자로 채우고 뼈별로 큐브를 합친다. 안 보이는 면은 내보내지 않는다.
3. 각 면의 텍셀을 매끈한 표면에 투영해 셀 셰이딩 + 근육선 + 얼굴 그림을 굽는다 (`anime_shader.py`).
4. 게임에서는 `TitanGeoRenderer` 가 면별 기본 밝기를 꺼서, 구운 명암이 그대로 보인다.

```
python3 build.py pure_small /tmp/out      # geo.json, png, animation.json, preview.png
cp /tmp/out/pure_small.{geo.json,animation.json,png} → assets/aot/{geo,animations,textures}/entity/titan/
```
모델 키(px)를 `TitanKind.modelHeight()` 에 맞춰 적을 것 (pure_small = 63.5px).
