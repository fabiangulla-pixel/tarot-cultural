"""Exporta la parte visual a ONNX y crea una versión comprimida a 8 bits."""

import argparse
from pathlib import Path

import numpy as np
import onnxruntime as ort
import torch
from embeber import cargar_modelo
from onnxruntime.quantization import QuantType, quantize_dynamic

p = argparse.ArgumentParser()
p.add_argument("--pesos", required=True)
p.add_argument("--salida", required=True)
a = p.parse_args()

visual = cargar_modelo(a.pesos).visual
x = torch.randn(1, 3, 224, 224)
torch.onnx.export(
    visual,
    x,
    a.salida,
    input_names=["imagen"],
    output_names=["embedding"],
    opset_version=17,
    dynamo=False,
)
chico = str(Path(a.salida).with_suffix(".int8.onnx"))
quantize_dynamic(
    a.salida, chico, weight_type=QuantType.QUInt8, op_types_to_quantize=["MatMul", "Gemm"]
)

with torch.no_grad():
    esperado = visual(x).numpy()[0]
for ruta in (a.salida, chico):
    v = ort.InferenceSession(ruta).run(None, {"imagen": x.numpy()})[0][0]
    cos = v @ esperado / np.linalg.norm(v) / np.linalg.norm(esperado)
    print(f"{ruta}: {Path(ruta).stat().st_size / 1e6:.0f} MB, similitud {cos:.4f}")
