/*
 * Copyright (c) 2024 ModCore Inc. All rights reserved.
 *
 * This code is part of ModCore Inc.'s Essential Mod repository and is protected
 * under copyright registration # TX0009138511. For the full license, see:
 * https://github.com/EssentialGG/Essential/blob/main/LICENSE
 *
 * You may not use, copy, reproduce, modify, sell, license, distribute,
 * commercialize, or otherwise exploit, or create derivative works based
 * upon, this file or any other in this repository, all of which is reserved by Essential.
 */
package gg.essential.gui.screenshot.editor

import gg.essential.elementa.UIComponent
import gg.essential.elementa.components.UIBlock
import gg.essential.elementa.components.UIContainer
import gg.essential.elementa.components.Window
import gg.essential.elementa.constraints.*
import gg.essential.elementa.dsl.*
import gg.essential.elementa.effects.ScissorEffect
import gg.essential.elementa.renderer.ElementaExtractor
import gg.essential.elementa.renderer.SpecialRenderer
import gg.essential.gui.EssentialPalette
import gg.essential.gui.elementa.state.v2.State
import gg.essential.gui.elementa.state.v2.memo
import gg.essential.gui.elementa.state.v2.mutableStateOf
import gg.essential.gui.screenshot.ScreenshotId
import gg.essential.gui.screenshot.editor.change.CropChange
import gg.essential.gui.screenshot.editor.change.EditHistory
import gg.essential.gui.screenshot.editor.tools.PenTool
import gg.essential.gui.screenshot.image.ScreenshotImage
import gg.essential.gui.screenshot.providers.RegisteredTexture
import gg.essential.universal.UGraphics
import gg.essential.universal.UResolution
import gg.essential.universal.render.UGpuBuffer
import gg.essential.universal.render.UGpuFormat
import gg.essential.universal.render.UGpuTexture
import gg.essential.util.animateColor
import gg.essential.util.image.bitmap.ByteBufferRgbaBitmap
import gg.essential.vigilance.gui.VigilancePalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.image.BufferedImage
import java.io.IOException
import javax.imageio.ImageIO
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

/**
 * Can be improved by abstracting cropping functions to a cropping [Tool] class
 */
class ScreenshotCanvas(
    val screenshot: State<RegisteredTexture?>,
    val editHistory: EditHistory,
) : UIContainer() {
    var onDraw: UIContainer.(Float, Float, Int) -> Unit = { _, _, _ -> }

    var mouseButton = -1

    private val padding = 2

    // screenshot [UIImage] which is currently being edited
    val screenshotDisplay = object : UIContainer() {

        override fun mouseMove(window: Window) {
            if (mouseButton != -1) {
                val (x, y) = getMousePosition()
                onDraw(x, y, mouseButton)
            }

            super.mouseMove(window)
        }

        override fun extractComponent(extractor: ElementaExtractor) {
            vectorEditingOverlay.extractComponent(extractor)
        }

    }.onMouseClick { event ->
        mouseButton = event.mouseButton
        event.stopPropagation()
    }.onMouseRelease {
        mouseButton = -1
    }.constrain {
        height = 100.percent() - (padding * 2).pixels()
        width = 100.percent() - (padding * 2).pixels()
        x = padding.pixels()
        y = padding.pixels()
    } childOf this


    val background = UIBlock(VigilancePalette.getModalBackground()).constrain {
        height = 100.percent()
        width = 100.percent()
    } childOf screenshotDisplay

    val draggingCrop = mutableStateOf<Crop?>(null)
    val cropSettings: State<Crop> = memo {
        draggingCrop()?.let { return@memo it }
        editHistory.history()
            .asReversed()
            .firstNotNullOfOrNull { (it as? CropChange)?.new }
            ?: Crop.DEFAULT
    }

    val retainedImage by UIContainer().constrain {
        x = basicXConstraint { it.parent.getLeft() + it.parent.getWidth() * cropSettings.getUntracked().left }
        y = basicYConstraint { it.parent.getTop() + it.parent.getHeight() * cropSettings.getUntracked().top }
        width = basicWidthConstraint { it.parent.getWidth() * cropSettings.getUntracked().width }
        height = basicHeightConstraint { it.parent.getHeight() * cropSettings.getUntracked().height }
    } childOf screenshotDisplay effect ScissorEffect()


    // anything drawn is displayed via this component
    // tools such as [PenTool] mutate its image and update it
    val vectorEditingOverlay: VectorEditingOverlay = VectorEditingOverlay().constrain {
        x = 0.pixels boundTo screenshotDisplay
        y = 0.pixels boundTo screenshotDisplay
        height = 100.percent() boundTo screenshotDisplay
        width = 100.percent() boundTo screenshotDisplay
    } childOf retainedImage effect ScissorEffect()


    init {
        CropAlignment.values().forEach { alignment ->
            ImageCropItem(alignment) childOf this
        }
    }


    /**
     * Editing overlay which handles drawing all edits as well as drawing the parts of the screenshot retained from cropping.
     */
    open inner class VectorEditingOverlay : UIContainer() {
        // FIXME the image really shouldn't be inside of the overlay to begin with
        //  the whole component layout in this file is quite a mess
        val screenshotImage = ScreenshotImage(screenshot).constrain {
            width = 100.percent
            height = 100.percent
        } childOf this

        val overlay = object : UIComponent() {
            override fun extractComponent(extractor: ElementaExtractor) {
                val strokes = editHistory.history.getUntracked().filterIsInstance<PenTool.PenVectorStroke>()
                val guiScale = extractor.guiScale
                extractor.special(
                    (getLeft() * guiScale).roundToInt(),
                    (getTop() * guiScale).roundToInt(),
                    (getRight() * guiScale).roundToInt(),
                    (getBottom() * guiScale).roundToInt(),
                    PenTool.RendererFactory,
                    PenTool.RenderState.create(guiScale, getWidth(), getHeight(), 1f, strokes),
                )
            }
        }.constrain {
            width = 100.percent
            height = 100.percent
        } childOf this
    }

    suspend fun exportImage(original: ScreenshotId): BufferedImage {
        // Note: All current settings must be captured (and copied where mutable!) before we suspend
        return exportImage(
            original,
            UResolution.scaleFactor.toFloat(),
            screenshotDisplay.getWidth(),
            editHistory.history.getUntracked().filterIsInstance<PenTool.PenVectorStroke>().map { it.copy() },
            cropSettings.getUntracked(),
        )
    }

    private suspend fun exportImage(
        original: ScreenshotId,
        guiScale: Float,
        previewWidth: Float,
        penStrokes: List<PenTool.PenVectorStroke>,
        cropSettings: Crop,
    ): BufferedImage {
        val screenshot = withContext(Dispatchers.IO) {
            original.open().use { ImageIO.read(it) }
                ?: throw IOException("Failed to load original image from $original")
        }

        val fullWidth = screenshot.width
        val fullHeight = screenshot.height
        val scale = fullWidth / (previewWidth * guiScale)

        val device = UGraphics.getDevice()
        val texture = device.createTexture(
            null,
            UGpuTexture.Usage.COPY_DST + UGpuTexture.Usage.RENDER_ATTACHMENT + UGpuTexture.Usage.COPY_SRC,
            UGpuFormat.DEFAULT_RGBA,
            fullWidth,
            fullHeight,
        )
        device.clearColor(texture, 0f, 0f, 0f, 0f)

        val textureView = device.createTextureView(texture)
        val renderer = PenTool.RendererFactory.create()
        renderer.render(textureView, listOf(SpecialRenderer.Instance(
            0, 0, fullWidth, fullHeight,
            0, 0, fullWidth, fullHeight,
            PenTool.RenderState.create(
                1f,
                fullWidth.toFloat(),
                fullHeight.toFloat(),
                scale,
                penStrokes,
            )
        )))
        renderer.close()
        textureView.close()

        val gpuBuffer = device.createBuffer(UGpuBuffer.Usage.COPY_DST + UGpuBuffer.Usage.MAP_READ, fullWidth * fullHeight * 4L)
        device.copyTextureToBuffer(
            texture, 0, 0,
            gpuBuffer.slice(), 0, 0, fullWidth, fullHeight,
            fullWidth, fullHeight, 0, 0
        )
        texture.close()

        device.createFence().use { fence ->
            while (!fence.awaitCompletion(0)) {
                kotlinx.coroutines.delay(10.milliseconds)
            }
        }

        val mappedGpuBuffer = device.mapBuffer(gpuBuffer.slice(), read = true, write = false)
        val buffer = ByteBufferRgbaBitmap(fullWidth, fullHeight, mappedGpuBuffer.data)
        val imgData = IntArray(fullWidth * fullHeight)
        withContext(Dispatchers.Default) {
            var i = 0
            for (y in (0 until buffer.height).reversed()) {
                for (x in 0 until buffer.width) {
                    imgData[i++] = buffer[x, y].argb.toInt()
                }
            }
        }
        mappedGpuBuffer.close()
        gpuBuffer.close()

        return withContext(Dispatchers.Default) {
            val image = BufferedImage(
                fullWidth,
                fullHeight,
                BufferedImage.TYPE_INT_ARGB
            )
            image.setRGB(0, 0, fullWidth, fullHeight, imgData, 0, fullWidth)
            screenshot.graphics.drawImage(image, 0, 0, null)


            val left = (fullWidth * cropSettings.left).toInt()
            val right = (fullWidth * cropSettings.right).toInt()
            val top = (fullHeight * cropSettings.top).toInt()
            val bottom = (fullHeight * cropSettings.bottom).toInt()

            screenshot.getSubimage(left, top, right - left, bottom - top)
        }
    }

    inner class ImageCropItem(val alignment: CropAlignment) : UIContainer() {

        //Accounts for position inside the element that we are dragging from
        var xDragOffset = 0f
        var yDragOffset = 0f

        init {
            constrain {
                height = 15.pixels()
                width = 15.pixels()
                x = if (alignment.centerX) {
                    CenterConstraint()
                } else {
                    (-padding).pixels(alignOpposite = alignment.alignOpX)
                } boundTo retainedImage
                y = if (alignment.centerY) {
                    CenterConstraint()
                } else {
                    (-padding).pixels(alignOpposite = alignment.alignOpY)
                } boundTo retainedImage
            }

            if (alignment.corner) {
                addChild {
                    UIBlock(EssentialPalette.TEXT).constrain {
                        x = (if (alignment.alignOpX) 0 else 0).pixels(alignOpposite = false, alignOutside = false)
                        y = 0.pixels(alignOpposite = alignment.alignOpY, alignOutside = false)
                        width = 15.pixels()
                        height = 2.pixels()
                    }
                }
                addChild {
                    UIBlock(EssentialPalette.TEXT).constrain {
                        x = 0.pixels(alignOpposite = alignment.alignOpX, alignOutside = false)
                        y = (if (alignment.alignOpY) 0 else 0).pixels(alignOpposite = false, alignOutside = false)
                        width = 2.pixels()
                        height = 15.pixels()
                    }
                }
            } else {
                addChild {
                    UIBlock(EssentialPalette.TEXT).constrain {
                        x = 0.pixels(alignOpposite = alignment.alignOpX, alignOutside = false)
                        y = 0.pixels(alignOpposite = alignment.alignOpY, alignOutside = false)
                        height = (if (alignment.centerY) 15 else 2).pixels()
                        width = (if (alignment.centerX) 15 else 2).pixels()
                    }
                }
            }

            onMouseEnter {
                children.forEach { it.animateColor(EssentialPalette.TEXT_HIGHLIGHT) }
            }
            onMouseLeave {
                children.forEach { it.animateColor(EssentialPalette.TEXT) }
            }
            var currDragStart: Crop? = null
            onMouseClick {
                currDragStart = cropSettings.getUntracked()
                draggingCrop.set(currDragStart)
                xDragOffset = it.relativeX + if (alignment.alignOpX) padding else -padding
                yDragOffset = it.relativeY + if (alignment.alignOpY) padding else -padding
            }
            onMouseRelease {
                val oldCrop = currDragStart ?: return@onMouseRelease
                val newCrop = draggingCrop.getUntracked() ?: return@onMouseRelease
                if (oldCrop != newCrop) {
                    editHistory.pushChange(CropChange(oldCrop, newCrop))
                }
                draggingCrop.set(null)
                currDragStart = null
            }
            onMouseDrag { _, _, _ ->
                if (currDragStart != null) {
                    //When dragging the position items, we want to take the position inside the item into account
                    val (mouseX, mouseY) = getMousePosition()
                    val relativeX = mouseX - screenshotDisplay.getLeft()
                    val relativeY = mouseY - screenshotDisplay.getTop()

                    val adjustedMouseX =
                        if (alignment.alignOpX) (relativeX + (getWidth() - xDragOffset)) else relativeX - xDragOffset
                    val adjustedMouseY =
                        if (alignment.alignOpY) (relativeY + (getHeight() - yDragOffset)) else relativeY - yDragOffset

                    val (x, y) = getRelativeMousePosition(adjustedMouseX, adjustedMouseY)

                    val minSize = .1f
                    var crop = draggingCrop.getUntracked()!!
                    for (side in alignment.sides) {
                        crop = when (side) {
                            CropAlignment.TOP_CENTER -> crop.copy(top = y.coerceAtMost(crop.bottom - minSize))
                            CropAlignment.RIGHT_CENTER -> crop.copy(right = x.coerceAtLeast(crop.left + minSize))
                            CropAlignment.BOTTOM_CENTER -> crop.copy(bottom = y.coerceAtLeast(crop.top + minSize))
                            CropAlignment.LEFT_CENTER -> crop.copy(left = x.coerceAtMost(crop.right - minSize))
                            else -> throw AssertionError("unreachable")
                        }
                    }
                    draggingCrop.set(crop)
                }
            }
        }
    }

    /**
     * Returns the x / y percentage [mouseX] and [mouseY] are inside of [screenshotDisplay]
     */
    fun getRelativeMousePosition(mouseX: Float, mouseY: Float): Pair<Float, Float> {
        val width = screenshotDisplay.getWidth()
        val height = screenshotDisplay.getHeight()
        return (mouseX / width).coerceIn(0f..1f) to (mouseY / height).coerceIn(0f..1f)
    }

    enum class CropAlignment(
        val alignOpX: Boolean,
        val alignOpY: Boolean,
        val centerX: Boolean = false,
        val centerY: Boolean = false,
        val corner: Boolean
    ) {
        TOP_LEFT(alignOpX = false, alignOpY = false, corner = true),
        TOP_CENTER(alignOpX = false, alignOpY = false, centerX = true, corner = false),
        TOP_RIGHT(alignOpX = true, alignOpY = false, corner = true),
        RIGHT_CENTER(alignOpX = true, alignOpY = false, centerY = true, corner = false),
        BOTTOM_RIGHT(alignOpX = true, alignOpY = true, corner = true),
        BOTTOM_CENTER(alignOpX = false, alignOpY = true, centerX = true, corner = false),
        BOTTOM_LEFT(alignOpX = false, alignOpY = true, corner = true),
        LEFT_CENTER(alignOpX = false, alignOpY = false, centerY = true, corner = false);

        val sides: List<CropAlignment>
            get() = when (this) {
                TOP_LEFT -> listOf(TOP_CENTER, LEFT_CENTER)
                TOP_RIGHT -> listOf(TOP_CENTER, RIGHT_CENTER)
                BOTTOM_LEFT -> listOf(BOTTOM_CENTER, LEFT_CENTER)
                BOTTOM_RIGHT -> listOf(BOTTOM_CENTER, RIGHT_CENTER)
                else -> listOf(this)
            }
    }

    data class Crop(val left: Float, val right: Float, val top: Float, val bottom: Float) {
        val width = right - left
        val height = bottom - top

        companion object {
            val DEFAULT = Crop(0f, 1f, 0f, 1f)
        }
    }
}