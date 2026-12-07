package gay.ehuh.api.version

object VersionText {
    @JvmStatic
    fun literal(text: String): net.minecraft.text.Text = net.minecraft.text.Text.literal(text)
}