package ir.clockapp.core.designsystem

/** Presentation-only surface roles. Never writes or changes the saved palette. */
internal data class SurfaceRoles(val raised:Long,val controlOutline:Long)
internal object SurfaceRolePolicy {
    fun resolve(p:ClockPalette):SurfaceRoles {
        // Keep the original text colors readable in selected and elevated containers.
        val raised=listOf(8,4,0).map{ColorMath.blend(p.primary,p.surface,it)}
            .firstOrNull{bg->
                ClockPalettes.contrast(p.onSurface,bg)>=4.5 &&
                    ClockPalettes.contrast(p.muted,bg)>=4.5 &&
                    ClockPalettes.contrast(p.primary,bg)>=3.0
            }?:p.surface
        return SurfaceRoles(raised,SemanticInk.readable(p.outline,p.surface,p.onSurface,3.0))
    }
}
