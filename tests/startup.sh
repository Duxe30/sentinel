#!/bin/bash
# JVM regression test. Run against the app sources, with a pre-attach Context guard.
set -eu
cd "${1:-$(dirname "$0")/..}"
: "${JAR:=$ANDROID_HOME/platforms/android-35/android.jar}"
D=$(mktemp -d)
trap 'rm -rf "$D"' EXIT
mkdir -p "$D"/{api,classes,guard}
if [ -n "${ECJ:-}" ]; then compiler=(java -jar "$ECJ" -1.8 -nowarn); else compiler=(javac -source 8 -target 8); fi
"${compiler[@]}" -encoding UTF-8 -classpath "$JAR" -d "$D/classes" java/iq/dhergam/saff/*.java
cat > "$D/api/Context.java" <<'JAVA'
package android.content;
public class Context {
 public SharedPreferences getSharedPreferences(String name, int mode) {
  throw new AssertionError("Context used before Activity attachment: "+name);
 }
}
JAVA
cat > "$D/api/Activity.java" <<'JAVA'
package android.app;
public class Activity extends android.content.Context {}
JAVA
cat > "$D/api/Check.java" <<'JAVA'
public class Check {
 public static void main(String[] args) throws Exception {
  Class.forName("iq.dhergam.saff.Browse").getConstructor().newInstance();
  System.out.println("PASS: Browse constructed without pre-attachment access");
 }
}
JAVA
"${compiler[@]}" -classpath "$JAR" -d "$D/guard" "$D"/api/*.java
java -cp "$D/guard:$D/classes:$JAR" Check
