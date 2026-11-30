#!/bin/sh
# Host tests exercise the real recorder classes without Android or car hardware.
set -eu
M=$(cd "$(dirname "$0")/../.." && pwd)
CP=$(mktemp -d)
trap 'rm -rf "$CP"' EXIT
J="$M/src/hmgapi/mods/wireless/dipo"
javac --release 8 -d "$CP" "$J/SessionLogPolicy.java" "$J/SessionLogWriter.java" "$J/PreSessionEvents.java" "$M/tests/SessionLogPolicyTest.java" "$M/tests/SessionLogWriterTest.java"
java -cp "$CP" hmgapi.mods.wireless.dipo.SessionLogPolicyTest
java -cp "$CP" hmgapi.mods.wireless.dipo.SessionLogWriterTest
# Root exporter is Java-only and tested without a vehicle or mounted USB drive.
javac --release 8 -d "$CP" "$M/src/hmgapi/mods/sessionexport/SessionExporter.java" "$M/tests/SessionExporterTest.java"
java -cp "$CP" hmgapi.mods.sessionexport.SessionExporterTest

javac --release 8 -cp "$CP" -d "$CP" "$J/DiagnosticJournal.java" "$M/tests/DiagnosticJournalTest.java"
java -cp "$CP" hmgapi.mods.wireless.dipo.DiagnosticJournalTest

javac --release 8 -cp "$CP" -d "$CP" "$J/IdentityJournal.java" "$M/tests/IdentityJournalTest.java"
java -cp "$CP" hmgapi.mods.wireless.dipo.IdentityJournalTest

javac --release 8 -cp "$CP" -d "$CP" "$M/tests/RecordingExportFixture.java" "$M/tests/RecordingExportTest.java"
java -cp "$CP" hmgapi.mods.sessionexport.RecordingExportTest
