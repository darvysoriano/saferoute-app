# Reglas de R8 para la variante release (SDD §16.4, DEPLOYMENT_GUIDE §4).
# Retrofit, OkHttp, Room, Hilt, WorkManager, Tink y Play Services traen sus propias reglas.

# --- JSON (Moshi por reflexión) ---------------------------------------------------------------
# Los cuerpos del API son clases con campos públicos que Moshi lee y escribe por reflexión. Sin
# estas reglas R8 quita o renombra los campos y las peticiones salen vacías ({}).
-keep class mx.saferoute.app.**Dto { <init>(); <fields>; }
-keep class mx.saferoute.app.**Dto$* { <init>(); <fields>; }
-keep class mx.saferoute.app.**Dtos$* { <init>(); <fields>; }
# Moshi necesita el tipo genérico de los campos (List<MemberDto>) y Retrofit el de Call<T>.
-keepattributes Signature, InnerClasses, EnclosingMethod, *Annotation*

# --- Registros -------------------------------------------------------------------------------
# Sin registros de depuración en release; los avisos y errores se conservan sin datos personales
# (RNF-SEG-08).
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static boolean isLoggable(java.lang.String, int);
}

# --- Reportes de fallos ----------------------------------------------------------------------
# Conserva archivo y línea para leer los reportes con el mapping.txt de la versión.
-keepattributes SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile
