package com.bekaryab.qadamevents.ui.auth

import android.app.ActivityManager
import android.content.Context
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.filament.Camera
import com.google.android.filament.Engine
import com.google.android.filament.gltfio.FilamentInstance
import dev.romainguy.kotlin.math.Float3
import io.github.sceneview.EngineRenderInvalidators
import io.github.sceneview.FrameRatePolicy
import io.github.sceneview.SceneView
import io.github.sceneview.SurfaceType
import io.github.sceneview.loaders.EnvironmentLoader
import io.github.sceneview.loaders.MaterialLoader
import io.github.sceneview.loaders.ModelLoader
import io.github.sceneview.node.CameraNode
import io.github.sceneview.node.ModelNode
import io.github.sceneview.rememberCameraNode
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberEnvironment
import io.github.sceneview.rememberEnvironmentLoader
import io.github.sceneview.rememberFillLightNode
import io.github.sceneview.rememberMainLightNode
import io.github.sceneview.rememberMaterialLoader
import io.github.sceneview.rememberModelLoader
import kotlin.math.atan
import kotlin.math.max
import kotlinx.coroutines.CancellationException

private const val TAG = "AuthHeaderModel3D"
private const val HEADER_CAMERA_FOCAL_LENGTH_MM = 38.0
private const val HEADER_CAMERA_TARGET_FILL = 0.91

/**
 * Single shared Filament/SceneView engine and asset-loader bundle allocated
 * once for the Auth screen and reused across all four 3D header models
 * (`welcome_app.glb`, `coming_soon_app.glb`, `find_your_app.glb`,
 * `life_path_app.glb`). SceneView's remembered hooks automatically tear down
 * these resources when the Auth flow leaves composition.
 */
@Stable
class Auth3DModelResources(
    val engine: Engine,
    val modelLoader: ModelLoader,
    val materialLoader: MaterialLoader,
    val environmentLoader: EnvironmentLoader,
    val lifecycleOwner: LifecycleOwner,
    val isLifecycleResumed: () -> Boolean
)

/**
 * Remembers one shared [Auth3DModelResources] instance, or returns `null` in
 * Compose preview mode or on devices without OpenGL ES 3.0 support.
 */
@Composable
fun rememberAuth3DModelResources(): Auth3DModelResources? {
    if (LocalInspectionMode.current) return null

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val glSupported = remember(context) { supportsFilamentGlEs3(context) }
    if (!glSupported) return null

    var isLifecycleResumed by remember(lifecycleOwner) {
        mutableStateOf(
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        )
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isLifecycleResumed = true
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP -> isLifecycleResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    val materialLoader = rememberMaterialLoader(engine)
    val environmentLoader = rememberEnvironmentLoader(engine)

    return remember(engine, modelLoader, materialLoader, environmentLoader, lifecycleOwner) {
        Auth3DModelResources(
            engine = engine,
            modelLoader = modelLoader,
            materialLoader = materialLoader,
            environmentLoader = environmentLoader,
            lifecycleOwner = lifecycleOwner,
            isLifecycleResumed = { isLifecycleResumed }
        )
    }
}

/**
 * Reusable static, transparent 3D `.glb` header composable shared across Login
 * and Register headers.
 *
 * - Reads the loaded model's real `boundingBox` (`center` & `halfExtent`) and the
 *   measured `TextureView` pixel dimensions (`onSizeChanged`), positioning a front-facing
 *   camera so the extruded 3D word fills ~91% of its container width/height cleanly
 *   with zero bevel clipping.
 * - Renders via `SurfaceType.TextureSurface` (`TextureView`) + `isOpaque = false`
 *   so Compose `graphicsLayer` transforms animate smoothly over `#BFE0E1`.
 * - Locked front-facing with no rotation, idle wobble, or touch drag/orbit.
 * - Falls back gracefully to [fallbackContent] if OpenGL ES 3.0 or GLB loading fails.
 */
@Composable
fun AuthHeaderModel3D(
    assetPath: String,
    isActive: Boolean,
    resources: Auth3DModelResources?,
    modifier: Modifier = Modifier,
    fallbackAlignment: Alignment = Alignment.CenterStart,
    targetFill: Double = HEADER_CAMERA_TARGET_FILL,
    fallbackContent: @Composable BoxScope.() -> Unit = {}
) {
    val context = LocalContext.current
    val hasAsset = remember(context, assetPath) {
        resources != null && assetExists(context, assetPath)
    }
    var loadFailed by remember(assetPath, resources) {
        mutableStateOf(resources == null || !hasAsset)
    }

    if (resources == null || loadFailed) {
        Box(
            modifier = modifier,
            contentAlignment = fallbackAlignment,
            content = fallbackContent
        )
        return
    }

    val environment = rememberEnvironment(
        environmentLoader = resources.environmentLoader,
        isOpaque = false
    )
    val mainLightNode = rememberMainLightNode(resources.engine) {
        intensity = 98_000f
    }
    val fillLightNode = rememberFillLightNode(resources.engine) {
        intensity = 55_000f
    }
    val cameraNode = rememberCameraNode(resources.engine) {
        focalLength = HEADER_CAMERA_FOCAL_LENGTH_MM
    }

    var modelInstance by remember(resources, assetPath) {
        mutableStateOf<FilamentInstance?>(null)
    }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(resources.modelLoader, assetPath) {
        try {
            val loaded = resources.modelLoader.loadModelInstance(assetPath)
            if (loaded == null) {
                Log.w(TAG, "GLB asset returned null: $assetPath")
                loadFailed = true
            } else {
                modelInstance = loaded
                EngineRenderInvalidators.requestRender(resources.engine)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            Log.w(TAG, "Unable to load 3D GLB model $assetPath", error)
            loadFailed = true
        }
    }

    LaunchedEffect(cameraNode, modelInstance, viewportSize, targetFill) {
        val loaded = modelInstance ?: return@LaunchedEffect
        if (viewportSize.width <= 0 || viewportSize.height <= 0) return@LaunchedEffect
        frameCameraToModelFront(
            cameraNode = cameraNode,
            modelInstance = loaded,
            viewportWidth = viewportSize.width,
            viewportHeight = viewportSize.height,
            targetFill = targetFill
        )
        EngineRenderInvalidators.requestRender(resources.engine)
    }

    val resumed = resources.isLifecycleResumed()
    LaunchedEffect(resources.engine, modelInstance, isActive, resumed) {
        if (modelInstance != null && isActive && resumed) {
            EngineRenderInvalidators.requestRender(resources.engine)
        }
    }

    DisposableEffect(assetPath) {
        onDispose {
            modelInstance = null
        }
    }

    Box(
        modifier = modifier.onSizeChanged { newSize ->
            if (newSize != viewportSize) {
                viewportSize = newSize
            }
        }
    ) {
        SceneView(
            modifier = Modifier.fillMaxSize(),
            surfaceType = SurfaceType.TextureSurface,
            engine = resources.engine,
            modelLoader = resources.modelLoader,
            materialLoader = resources.materialLoader,
            environmentLoader = resources.environmentLoader,
            isOpaque = false,
            frameRatePolicy = FrameRatePolicy.OnDemand(),
            autoCenterContent = false,
            autoFitContent = false,
            environment = environment,
            mainLightNode = mainLightNode,
            fillLightNode = fillLightNode,
            cameraNode = cameraNode,
            cameraManipulator = null,
            disallowParentIntercept = false,
            lifecycle = resources.lifecycleOwner.lifecycle
        ) {
            val loaded = modelInstance
            if (loaded != null) {
                ModelNode(
                    modelInstance = loaded,
                    autoAnimate = false,
                    position = Float3(0f, 0f, 0f),
                    rotation = Float3(0f, 0f, 0f)
                )
            }
        }
    }
}

/**
 * Frames [cameraNode] directly centered on the front face (`+Z`) of [modelInstance]'s
 * `boundingBox` so the 3D text fills [targetFill] (~91%) of whichever axis
 * (horizontal or vertical) constrains the fit first, avoiding bevel clipping.
 */
private fun frameCameraToModelFront(
    cameraNode: CameraNode,
    modelInstance: FilamentInstance,
    viewportWidth: Int,
    viewportHeight: Int,
    targetFill: Double
) {
    val box = modelInstance.asset.boundingBox
    val center = box.center
    val halfExtent = box.halfExtent

    val cx = center[0]
    val cy = center[1]
    val cz = center[2]

    val halfW = halfExtent[0].coerceAtLeast(0.001f).toDouble()
    val halfH = halfExtent[1].coerceAtLeast(0.001f).toDouble()
    val halfD = halfExtent[2].coerceAtLeast(0.001f).toDouble()

    val aspect = (viewportWidth.toDouble() / viewportHeight.coerceAtLeast(1).toDouble())
        .coerceAtLeast(0.1)
    val fill = targetFill.coerceIn(0.5, 0.96)

    // 35mm vertical gate height (24mm) matches CameraFramingKt.verticalFovDegreesForFocalLength.
    val tanHalfY = 12.0 / HEADER_CAMERA_FOCAL_LENGTH_MM
    val tanHalfX = tanHalfY * aspect
    val fovYDegrees = Math.toDegrees(2.0 * atan(tanHalfY))

    val distFromFrontX = halfW / (tanHalfX * fill)
    val distFromFrontY = halfH / (tanHalfY * fill)
    val distFromFront = max(distFromFrontX, distFromFrontY).toFloat().coerceAtLeast(0.05f)

    val near = (distFromFront * 0.1f).coerceIn(0.01f, 0.5f)
    val far = (distFromFront + (halfD.toFloat() * 4f) + 50f)

    cameraNode.focalLength = HEADER_CAMERA_FOCAL_LENGTH_MM
    cameraNode.near = near
    cameraNode.far = far
    cameraNode.setProjection(
        fovInDegrees = fovYDegrees,
        aspect = aspect,
        near = near.toDouble(),
        far = far.toDouble(),
        direction = Camera.Fov.VERTICAL
    )

    val target = Float3(cx, cy, cz)
    val eye = Float3(cx, cy, cz + halfD.toFloat() + distFromFront)
    cameraNode.position = eye
    cameraNode.lookAt(
        eye = eye,
        center = target,
        up = Float3(0f, 1f, 0f)
    )
}

private fun supportsFilamentGlEs3(context: Context): Boolean {
    return try {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val glVersion = manager?.deviceConfigurationInfo?.reqGlEsVersion ?: 0
        glVersion >= 0x30000
    } catch (_: Throwable) {
        false
    }
}

private fun assetExists(context: Context, assetPath: String): Boolean {
    return try {
        context.assets.open(assetPath).use { true }
    } catch (_: Throwable) {
        false
    }
}
