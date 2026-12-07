package gay.ehuh.api.version

import net.minecraft.util.Identifier

object VersionId {
    @JvmStatic
    fun of(namespace: String, path: String): Identifier = Identifier.of(namespace, path)
}