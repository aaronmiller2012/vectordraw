#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "$0")"
bash TEST_RELEASE_INVENTORY.sh
bash TEST_SOURCE_INTEGRITY.sh
tmp=$(mktemp -d); trap 'rm -rf "$tmp"' EXIT
find core/src/main/java core/src/test/java -name '*.java' -print0 | xargs -0 javac --release 8 -Xlint:all,-options -d "$tmp"
java -ea -cp "$tmp" com.vectordraw.core.GeometryGate
java -ea -cp "$tmp" com.vectordraw.core.OutlineLayerGate

java -ea -cp "$tmp" com.vectordraw.core.DrawInteractionGate
java -ea -cp "$tmp" com.vectordraw.core.ManualDrawingGate
java -ea -cp "$tmp" com.vectordraw.core.LayerGestureGate
java -ea -cp "$tmp" com.vectordraw.core.CompositionGate
java -ea -cp "$tmp" com.vectordraw.core.MediaGate
java -ea -cp "$tmp" com.vectordraw.core.ConstructionGate

java -ea -cp "$tmp" com.vectordraw.core.PrecisionPickingGate

java -ea -cp "$tmp" com.vectordraw.core.PathEditingGate

java -ea -cp "$tmp:core/src/test/resources" com.vectordraw.core.CompoundPathGate

java -ea -cp "$tmp" com.vectordraw.core.ContourEditingGate

java -ea -cp "$tmp" com.vectordraw.core.PrecisionEditingGate

java -ea -cp "$tmp" com.vectordraw.core.InputPrecisionGate

java -ea -cp "$tmp:core/src/test/resources" com.vectordraw.core.RichDocumentGate

java -ea -cp "$tmp" com.vectordraw.core.WorkspaceBackupGate

java -ea -cp "$tmp:core/src/test/resources" com.vectordraw.core.EditorReliabilityGate

java -ea -cp "$tmp" com.vectordraw.core.WorkflowSafetyGate

java -ea -cp "$tmp:core/src/test/resources" com.vectordraw.core.ProductionGate

java -ea -cp "$tmp:core/src/test/resources" com.vectordraw.core.FinalArchitectureGate

java -ea -cp "$tmp" com.vectordraw.core.MathematicalCorrectnessGate

java -ea -cp "$tmp" com.vectordraw.core.BrushPresetGate

java -ea -cp "$tmp" com.vectordraw.core.ContextToolsGate

java -ea -cp "$tmp" com.vectordraw.core.WorkspaceLayoutGate

java -ea -cp "$tmp" com.vectordraw.core.PressPolicyGate

java -ea -cp "$tmp" com.vectordraw.core.ObjectEditingGate

java -ea -cp "$tmp" com.vectordraw.core.DocumentCapacityGate

java -ea -cp "$tmp" com.vectordraw.core.EditorCommandsGate

java -ea -cp "$tmp" com.vectordraw.core.ObjectHandlesGate

java -ea -cp "$tmp" com.vectordraw.core.SliderRangeGate

java -ea -cp "$tmp" com.vectordraw.core.ViewportIndexGate

java -ea -cp "$tmp" com.vectordraw.core.FlattenedPathGate

java -ea -cp "$tmp" com.vectordraw.core.TessellationEdgeGate

java -ea -cp "$tmp" com.vectordraw.core.ObjectGroupGate

java -ea -cp "$tmp" com.vectordraw.core.RepeatEditsGate
java -ea -cp "$tmp" com.vectordraw.core.ProjectPointerGate
java -ea -cp "$tmp" com.vectordraw.core.SymmetryGate
java -ea -cp "$tmp" com.vectordraw.core.SelectionToolsGate
