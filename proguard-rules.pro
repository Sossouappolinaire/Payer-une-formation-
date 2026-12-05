# Brouille les noms des classes et méthodes pour gêner la décompilation.
# Garde ce dont l'application a besoin pour continuer à fonctionner.
-keepattributes *Annotation*
-keep class org.json.** { *; }
-dontwarn org.json.**

# org.json est fourni par Android : on ne touche pas à ses classes.
-keep public class bj.sebpay.app.MainActivity
-keep public class bj.sebpay.app.ModuleActivity
-keep public class bj.sebpay.app.FormationActivity
