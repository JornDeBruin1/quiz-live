import { useState } from "react";
import { DndContext, closestCenter } from "@dnd-kit/core";
import { SortableContext, useSortable, arrayMove, verticalListSortingStrategy } from "@dnd-kit/sortable";
import { CSS } from "@dnd-kit/utilities";

function SortableItem({ answer }) {
  const { attributes, listeners, setNodeRef, transform, transition } = useSortable({ id: answer });
  const style = {
    transform: CSS.Translate.toString(transform),
    transition,
    touchAction: "none", // anders scrollt de telefoon in plaats van slepen
  };

  return (
    <button ref={setNodeRef} style={style} className="answer-option" {...attributes} {...listeners}>
      ☰ {answer}
    </button>
  );
}

function OrderAnswers({ answers, onAnswer }) {
  const [items, setItems] = useState(answers);

  function handleDragEnd({ active, over }) {
    if (!over || active.id === over.id) return;
    setItems((prev) => arrayMove(prev, prev.indexOf(active.id), prev.indexOf(over.id)));
  }

  return (
    <>
      <p>Sleep in de juiste volgorde</p>
      <DndContext collisionDetection={closestCenter} onDragEnd={handleDragEnd}>
        <SortableContext items={items} strategy={verticalListSortingStrategy}>
          <div style={{ display: "flex", flexDirection: "column", gap: "0.75rem" }}>
            {items.map((answer) => <SortableItem key={answer} answer={answer} />)}
          </div>
        </SortableContext>
      </DndContext>
      <button onClick={() => onAnswer(items)}>Verstuur</button>
    </>
  );
}

export default OrderAnswers;