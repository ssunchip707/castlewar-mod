# 거인 모델 제작 도구

```
cd tools/titan_model
python3 pure_small.py /tmp/titan          # 모델(.geo.json) + 텍스처(.png) 생성
python3 anims.py pure_small /tmp/titan/pure_small.animation.json
```
- `geo.py`: 큐브/뼈 모델링, GeckoLib 내보내기, 텍스처 굽기, 미리보기 렌더러
- `shading.py`: 명암(AO, 빛, 부위 색, 이빨/눈 그리기)
- 결과물은 `src/main/resources/assets/aot/{geo,animations,textures}/entity/titan/` 에 복사
