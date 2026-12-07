package gay.ehuh.api.cubemap

import net.minecraft.util.Identifier

object CubemapApi {
    const val FACE_COUNT = 6

    @JvmStatic
    fun faceIds(base: Identifier): List<Identifier> {
        val path = base.path.removeSuffix(".png")
        return (0 until FACE_COUNT).map { i -> Identifier.of(base.namespace, "${path}_${i}.png") }
    }

    @JvmStatic
    fun faceId(base: Identifier, index: Int): Identifier {
        require(index in 0 until FACE_COUNT) { "cubemap face index must be 0..5 (got $index)" }
        val path = base.path.removeSuffix(".png")
        return Identifier.of(base.namespace, "${path}_${index}.png")
    }
}