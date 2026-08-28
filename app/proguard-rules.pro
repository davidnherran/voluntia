# RISE — release rules. Minification disabled for the MVP; keep this file as the
# seam for future shrinking of the agent/serialization models.
-keepattributes *Annotation*, InnerClasses
-keep,includedescriptorclasses class org.rise.app.**$$serializer { *; }
-keepclassmembers class org.rise.app.** {
    *** Companion;
}
