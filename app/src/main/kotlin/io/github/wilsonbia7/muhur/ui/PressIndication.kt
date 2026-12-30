package io.github.wilsonbia7.muhur.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import kotlinx.coroutines.launch

/** A quiet tint while an element is pressed or focused with a keyboard. */
data class PressIndication(private val color: Color) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = Node(interactionSource, color)

    private class Node(private val source: InteractionSource, private val color: Color) : Modifier.Node(), DrawModifierNode {
        private val strength = Animatable(0f)

        override fun onAttach() {
            coroutineScope.launch {
                var pressed = 0
                var focused = 0
                source.interactions.collect {
                    when (it) {
                        is PressInteraction.Press -> pressed++
                        is PressInteraction.Release, is PressInteraction.Cancel -> pressed--
                        is FocusInteraction.Focus -> focused++
                        is FocusInteraction.Unfocus -> focused--
                    }
                    val active = pressed > 0 || focused > 0
                    launch { strength.animateTo(if (active) 1f else 0f, tween(if (active) 80 else 220)) }
                }
            }
        }

        override fun ContentDrawScope.draw() {
            drawContent()
            if (strength.value > 0f) drawRect(color.copy(alpha = color.alpha * strength.value))
        }
    }
}
