<%@ tag language="java" pageEncoding="UTF-8" body-content="empty" description="Rich text toolbar (Word style): format, size, color, alignment, lists" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ attribute name="extraClass" required="false" %>
<div class="editor-toolbar ${extraClass}" role="toolbar" aria-label="Formato de texto">
  <div class="tb-group">
    <button type="button" class="tb-btn fw-bold" data-cmd="bold" aria-label="Negrita" title="Negrita">B</button>
    <button type="button" class="tb-btn fst-italic" data-cmd="italic" aria-label="Cursiva" title="Cursiva">I</button>
    <button type="button" class="tb-btn text-decoration-underline" data-cmd="underline" aria-label="Subrayado" title="Subrayado">U</button>
    <span class="tb-sep"></span>
    <select class="tb-size" aria-label="Tamaño de letra" title="Tamaño de letra">
      <option value="">Tamaño</option><option value="2">Pequeño</option><option value="3">Normal</option>
      <option value="4">Mediano</option><option value="5">Grande</option><option value="6">Muy grande</option>
    </select>
    <span class="tb-colors" role="group" aria-label="Color del texto">
      <button type="button" class="tb-color" data-color="#1b1a19" style="--c:#1b1a19" aria-label="Texto negro" title="Negro"></button>
      <button type="button" class="tb-color" data-color="#b3261e" style="--c:#b3261e" aria-label="Texto rojo" title="Rojo"></button>
      <button type="button" class="tb-color" data-color="#1e5594" style="--c:#1e5594" aria-label="Texto azul" title="Azul"></button>
      <button type="button" class="tb-color" data-color="#2f7a4b" style="--c:#2f7a4b" aria-label="Texto verde" title="Verde"></button>
      <label class="tb-color tb-color-any" title="Otro color"><input type="color" class="tb-color-input" value="#6d1a2a" aria-label="Otro color de texto"></label>
    </span>
    <span class="tb-sep"></span>
    <button type="button" class="tb-btn" data-cmd="justifyLeft" aria-label="Alinear a la izquierda" title="Izquierda"><t:icon name="align-left" size="18"/></button>
    <button type="button" class="tb-btn" data-cmd="justifyCenter" aria-label="Centrar" title="Centrar"><t:icon name="align-center" size="18"/></button>
    <button type="button" class="tb-btn" data-cmd="justifyFull" aria-label="Justificar" title="Justificar"><t:icon name="align-justify" size="18"/></button>
    <span class="tb-sep"></span>
    <button type="button" class="tb-btn" data-cmd="insertUnorderedList" aria-label="Lista con viñetas" title="Lista con viñetas"><t:icon name="list-ul" size="18"/></button>
    <button type="button" class="tb-btn" data-cmd="insertOrderedList" aria-label="Lista numerada" title="Lista numerada"><t:icon name="list-ol" size="18"/></button>
  </div>
  <div class="tb-group">
    <button type="button" class="tb-btn tb-text" data-cmd="undo">Deshacer</button>
    <button type="button" class="tb-btn tb-text" data-cmd="redo">Rehacer</button>
  </div>
</div>
