#!/bin/sh
# Fast text checks for Flaremap, shared by the git hooks in .githooks and by any editor or agent hook.
# The rules and their IDs are in docs/standards.md (check code H); Gradle (Konsist, detekt, ktlint) stays the full gate.
#
#   scripts/check-staged.sh                    checks the files staged for commit, as staged
#   scripts/check-staged.sh FILE...            checks these files as they are on disk; a path is taken relative to the
#                                              directory the script is run from, or absolute
#   scripts/check-staged.sh --commit-msg FILE  checks a commit message file
#
# Exits 1 and lists each finding as path:line: rule: text when something fails, 2 on a usage error. Needs sh, git and
# perl (all part of Git for Windows, macOS and Linux). No path or file content ever reaches a shell.

set -u

git rev-parse --show-toplevel > /dev/null 2>&1 || {
    echo "check-staged: not inside a git work tree" >&2
    exit 2
}

exec perl -x "$0" "$@"

#!perl
use strict;
use warnings;
use Cwd qw(realpath);
use Encode qw(decode);
use File::Spec;
use IPC::Open2 qw(open2);

# The AI attribution lines (owner rule, PROC-06), one list for commit messages and for committed files. A co-author
# trailer is always refused; a "Generated with" line only when it names a coding tool or links to one.
my @ATTRIBUTION = (
    qr/^\s*co-authored-by\s*:/i,
    qr/\bgenerated\s+(?:with|by)\s+\[?\s*(?:claude|codex|copilot|gemini|chatgpt|cursor|aider|windsurf)\b/i,
    qr/\bgenerated\s+(?:with|by)\s+\[[^\]]*\]\(\s*https?:/i,
);

sub attribution_in {
    my ($line) = @_;
    return scalar grep { $line =~ $_ } @ATTRIBUTION;
}

sub git_output {
    my (@args) = @_;
    open(my $out, "-|", "git", @args) or die "check-staged: cannot run git\n";
    binmode($out);
    local $/;
    my $text = <$out> // "";
    close($out);
    return $text;
}

if (@ARGV && $ARGV[0] eq "--commit-msg") {
    if (@ARGV != 2) { print STDERR "usage: scripts/check-staged.sh --commit-msg FILE\n"; exit 2 }
    open(my $in, "<", $ARGV[1]) or do { print STDERR "check-staged: cannot read $ARGV[1]\n"; exit 2 };
    my @lines;
    while (my $line = <$in>) {
        $line =~ s/\r?\n\z//;
        # `git commit -v` puts the diff below the scissors line; it is not part of the message.
        last if $line =~ /^# -+ >8 -+$/;
        push @lines, $line unless $line =~ /^#/;
    }
    my $subject = (grep { /\S/ } @lines)[0] // "";
    my @bad;
    # PROC-06: Conventional Commits; merges, reverts and fixups that git writes itself are let through.
    unless ($subject =~ /^(?:Merge |Revert "|fixup! |squash! |amend! )/
        || $subject =~ /^(?:build|chore|ci|docs|feat|fix|perf|refactor|revert|style|test)(?:\([a-z0-9][a-z0-9._\/-]*\))?!?: \S/) {
        push @bad, "PROC-06: the subject is not a Conventional Commit (type(scope): summary): $subject";
    }
    for my $line (@lines) {
        push @bad, "PROC-06: AI attribution: $line" if attribution_in($line);
    }
    if (@bad) { print STDERR "commit message: $_\n" for @bad; exit 1 }
    exit 0;
}

my $root = realpath(git_output("rev-parse", "--show-toplevel") =~ s/\r?\n\z//r);
my $staged = !@ARGV;
my @bad;
my @paths;
my %disk;

if ($staged) {
    @paths = grep { length } split /\0/, git_output("diff", "--cached", "--name-only", "--diff-filter=ACMR", "-z");
} else {
    # Each argument against the directory the script was run from, then relative to the repository, so that it
    # matches the allowlists' keys.
    for my $arg (@ARGV) {
        my $given = $arg =~ /^[A-Za-z]:\\/ ? $arg =~ tr{\\}{/}r : $arg;
        my $full = -e $given ? realpath($given) : undef;
        if (!defined $full || !-f $full) {
            push @bad, "$arg: missing: no such file";
            next;
        }
        my $relative = File::Spec->abs2rel($full, $root);
        my $path = $relative =~ m{^\.\.(?:/|$)} ? $full : $relative;
        push @paths, $path;
        $disk{$path} = $full;
    }
}
chdir($root) or die "check-staged: cannot enter $root\n";

# Staged content, all through one `git cat-file --batch`, path by path; a path never reaches a shell.
my ($batch_out, $batch_in);
sub staged_content {
    my ($path) = @_;
    unless ($batch_in) {
        open2($batch_out, $batch_in, "git", "cat-file", "--batch") or die "check-staged: cannot run git\n";
        binmode($batch_out);
        binmode($batch_in);
    }
    return undef if $path =~ /\n/;
    print $batch_in ":$path\n";
    $batch_in->flush;
    my $header = <$batch_out>;
    return undef unless defined $header && $header =~ /^\S+ blob (\d+)\n\z/;
    my $size = $1;
    my $text = "";
    while (length($text) < $size) {
        my $read = read($batch_out, $text, $size - length($text), length($text));
        return undef unless $read;
    }
    read($batch_out, my $newline, 1);
    return $text;
}

sub disk_content {
    my ($file) = @_;
    open(my $in, "<", $file) or return undef;
    binmode($in);
    local $/;
    return scalar <$in>;
}

sub content {
    my ($path) = @_;
    return $staged ? staged_content($path) : disk_content($disk{$path} // $path);
}

# The allowlists of KT-02, KT-05 and KT-08 are read from the architecture tests (as staged, for a commit), so the hook and
# Konsist share one list.
my $ALLOWLISTS = "architecture-tests/src/test/kotlin/com/raddware/flaremap/architecturetests/Allowlists.kt";
my $allowlist_text = $staged ? staged_content($ALLOWLISTS) : disk_content($ALLOWLISTS);
push @bad, "$ALLOWLISTS: unreadable: the allowlists could not be read" unless defined $allowlist_text;
sub allowlist {
    my ($name) = @_;
    my $text = $allowlist_text // "";
    my %const;
    while ($text =~ /const\s+val\s+(\w+)\s*=\s*"([^"]*)"/g) { $const{$1} = $2 }
    my ($block) = $text =~ /internal\s+val\s+$name\s*=\s*listOf\((.*?)^\)/ms;
    my %files;
    for my $path (($block // "") =~ /"([^"]+\.kt)"/g) {
        $path =~ s/\$(\w+)/$const{$1} \/\/ "\$$1"/ge;
        $files{$path} = 1;
    }
    return \%files;
}
# A list of module directories, such as NOT_YET_LOCALIZED; undef when the list is not in the file.
sub module_list {
    my ($name) = @_;
    my ($block) = ($allowlist_text // "") =~ /internal\s+val\s+$name\s*=\s*listOf(?:<String>)?\((.*?)^\)/ms;
    return undef unless defined $block;
    return { map { $_ => 1 } code_of($block, 1) =~ /"([^"]+)"/g };
}
my $suppress_ok = allowlist("ALLOWED_SUPPRESSIONS");
my $catch_all_ok = allowlist("ALLOWED_CATCH_ALL");
my $dispatchers_ok = allowlist("ALLOWED_DISPATCHERS");
# L10N-01 and L10N-03 (ADR 0012): the modules whose texts are not yet moved to strings objects. The list only shrinks
# and is deleted with these lines in the migration's last step.
my $not_localized = defined $allowlist_text ? module_list("NOT_YET_LOCALIZED") : {};
push @bad, "$ALLOWLISTS: unreadable: the NOT_YET_LOCALIZED list could not be read" unless defined $not_localized;
$not_localized //= {};

my $GENERIC = qr/(?:kotlin\s*\.\s*|java\s*\.\s*lang\s*\.\s*)?(?:Throwable|Exception|RuntimeException|Error|NullPointerException|IndexOutOfBoundsException|ArrayIndexOutOfBoundsException|IllegalMonitorStateException)/;
my $SELF = "scripts/check-staged.sh";

# The ways to say left and right instead of start and end (UI-05); the same expression as UiRulesTest's LEFT_RIGHT.
my $LEFT_RIGHT = qr/\b(?:Arrangement|TextAlign|Alignment|Absolute\w+)\s*\.\s*(?:Top|Center|Bottom)?(?:Left|Right)\b|\b(?:Top|Center|Bottom)(?:Left|Right)\b|\b(?:Arrangement|Alignment)\s*\.\s*Absolute\b|\babsolute(?:Padding|Offset|SpacedBy|Aligned)\b|\bAbsolute(?:Alignment|RoundedCornerShape|CutCornerShape)\b|\b(?:padding|PaddingValues|DpRect|Rect|WindowInsets|Insets)\s*\([^()]*\b(?:left|right)\s*=(?!=)/;

sub line_of { my ($text, $at) = @_; return 1 + (substr($text, 0, $at) =~ tr/\n//) }

# The string-resource API of Compose resources by its qualified name (an import, aliased or not, a wildcard import or a
# qualified call), and the generated string and plural accessors; the same expression as LocalizationRulesTest's.
my $STRING_RESOURCE = qr/\borg\s*\.\s*jetbrains\s*\.\s*compose\s*\.\s*resources\s*\.\s*(?:stringResource|pluralStringResource|getString|getPluralString|StringResource|PluralStringResource|\*)(?!\w)|\bRes\s*\.\s*(?:string|plurals)\b/;

# The Unicode blocks of the Arabic script, the same ranges as the architecture tests' ARABIC_SCRIPT (L10N-03).
my $ARABIC = qr/[\x{0600}-\x{06FF}\x{0750}-\x{077F}\x{0870}-\x{089F}\x{08A0}-\x{08FF}\x{FB50}-\x{FDFF}\x{FE70}-\x{FEFF}\x{10E60}-\x{10E7F}\x{10EC0}-\x{10EFF}\x{1EC70}-\x{1ECBF}\x{1ED00}-\x{1ED4F}\x{1EE00}-\x{1EEFF}]/;

# A string literal blanked to spaces except its `${...}` templates, which are code; newlines stay.
sub blank_string {
    my ($literal) = @_;
    my $out = "";
    my $i = 0;
    while ($i < length $literal) {
        if (substr($literal, $i, 2) eq "\${") {
            my $depth = 0;
            my $j = $i + 1;
            for (; $j < length $literal; $j++) {
                my $c = substr($literal, $j, 1);
                $depth++ if $c eq "{";
                $depth-- if $c eq "}";
                last if $depth == 0;
            }
            $out .= substr($literal, $i, $j - $i + 1);
            $i = $j + 1;
        } else {
            $out .= substr($literal, $i, 1) eq "\n" ? "\n" : " ";
            $i++;
        }
    }
    return $out;
}

sub blank_token {
    my ($token, $keep_strings) = @_;
    return $token if $keep_strings && $token =~ /^["']/;
    # A quoted name of one run of letters and digits is still that name; a sentence (a test name) is not code.
    return $token if substr($token, 0, 1) eq "`" && $token =~ /^`[\p{L}\p{N}]*`?$/;
    return blank_string($token) if substr($token, 0, 1) eq "\"";
    return $token =~ s/[^\n]/ /gr;
}

# Comments blanked, and strings and backtick names blanked except string templates, so positions and line numbers
# stay. With $keep_strings only the comments are blanked (for a plugin id, which is a string).
sub code_of {
    my ($text, $keep_strings) = @_;
    $text =~ s#("""(?:.|\n)*?"""|"(?:\\.|\$\{[^}\n]*\}|[^"\\\n])*"|'(?:\\.|[^'\\\n])'|`[^`\n]*`|(?<block>\/\*(?:[^\/*]++|\/(?!\*)|\*(?!\/)|(?&block))*+\*\/)|\/\*(?:.|\n)*|\/\/[^\n]*)#
        blank_token($1, $keep_strings)
    #ge;
    return $text;
}

sub flag {
    my ($path, $text, $re, $rule) = @_;
    while ($text =~ /$re/g) {
        my $at = $-[0];
        my $hit = $& =~ s/\s+/ /gr;
        push @bad, sprintf("%s:%d: %s: %s", $path, line_of($text, $at), $rule, $hit);
    }
}

for my $path (@paths) {
    my $name = $path =~ s{.*/}{}r;
    # SEC-01: no secrets in commits.
    if ($name =~ /^\.env(?:\..*)?$/ && $name ne ".env.example"
        || $name =~ /\.(?:jks|keystore|p12|pfx|pem|key)$/i || $name =~ /^id_(?:rsa|ed25519|ecdsa)$/) {
        push @bad, "$path: SEC-01: a secret file";
        next;
    }
    # KT-02: no baseline file: exactly `detekt-baseline*.xml`, `lint-baseline*.xml` or `baseline.xml` (a Material icon such
    # as `baseline_arrow_back_24.xml` is not one).
    push @bad, "$path: KT-02: a baseline file"
        if $name =~ /^(?:(?:detekt|lint)-baseline[^\/]*|baseline)\.xml$/i;
    # L10N-01: no string or plural resource file outside the modules not yet moved (the M check of flaremap.checks).
    my $module = $path =~ m{^(.*?)/src/} ? $1 : "";
    push @bad, "$path: L10N-01: a string resource file; texts live in the module's Kotlin strings objects"
        if $path =~ m{(?:^|/)src/[^/]+/composeResources/values[^/]*/} && !$not_localized->{$module};
    my $text = content($path);
    unless (defined $text) {
        push @bad, "$path: unreadable: its content could not be read";
        next;
    }
    next if $path eq $SELF || $text =~ /\0/;
    flag($path, $text, qr/-----BEGIN [A-Z ]*PRIVATE KEY-----|\bAKIA[0-9A-Z]{16}\b|\bgh[pousr]_[A-Za-z0-9]{36,}\b|\bxox[abprs]-[A-Za-z0-9-]{10,}|\bsk-[A-Za-z0-9_-]{32,}|\bAIza[0-9A-Za-z_-]{35}\b/, "SEC-01: a secret");
    my $number = 0;
    for my $line (split /\n/, $text) {
        $number++;
        push @bad, "$path:$number: PROC-06: AI attribution: " . ($line =~ s/^\s+|\s+$//gr) if attribution_in($line);
    }

    next unless $path =~ /\.kts?$/;
    my $code = code_of($text);
    unless ($not_localized->{$module}) {
        # L10N-01: no string resource read, tests included.
        flag($path, $code, $STRING_RESOURCE, "L10N-01: string resource");
        # L10N-03: no Arabic-script character outside a module's Arabic strings files, core:localization's
        # AppLanguage.kt (each language's own name) and tests; read from the raw text, which the code view blanks.
        my $test_set = $path =~ m{/src/([^/]+)/} && $1 =~ /test/i;
        unless ($test_set || $name =~ /^Arabic\w*Strings\.kt$/ || $path =~ m{^core/localization/src/.*/AppLanguage\.kt$}) {
            my $number = 0;
            for my $line (split /\n/, decode("UTF-8", $text)) {
                $number++;
                push @bad, sprintf("%s:%d: L10N-03: an Arabic-script character (U+%04X) outside the Arabic strings files",
                    $path, $number, ord($1)) if $line =~ /($ARABIC)/;
            }
        }
    }
    # KT-01.
    flag($path, $code, qr/!!/, "KT-01: not-null assertion");
    # KT-02: the only allowed suppression is in the files of ALLOWED_SUPPRESSIONS; Konsist checks its exact id.
    flag($path, $code, qr/\@(?:\w+\s*:\s*)?(?:kotlin\s*\.\s*)?Suppress(?:Warnings|Lint)?\b/, "KT-02: suppression")
        unless $suppress_ok->{$path};
    # KT-04: no empty catch.
    flag($path, $code, qr/\bcatch\s*\([^)]*\)\s*\{\s*\}/, "KT-04: empty catch");
    # KT-02: a baseline in a build file, in any case and comments included (the M check of CheckBuildFileTask, which reads
    # the module build files and the root's, all named build.gradle.kts).
    flag($path, $text, qr/\bbaseline\b/i, "KT-02: baseline") if $name eq "build.gradle.kts";
    # KT-05: Dispatchers and the system clock only in the DI files of ALLOWED_DISPATCHERS; GlobalScope nowhere.
    flag($path, $code, qr/\bDispatchers\b|\bClock\s*\.\s*(?:System\b|\*)|\bkotlin\.time\.Clock\s+as\b/, "KT-05: dispatcher or system clock outside a DI file")
        unless $dispatchers_ok->{$path};
    flag($path, $code, qr/\bGlobalScope\b/, "KT-05: GlobalScope");
    # KMP-01: a common source set (`commonMain`, `commonTest`, `commonDebugTools`...) names no java, javax or android package.
    # The source set is the path segment right after the first `/src/`, as Konsist's `sourceSet` reads it.
    flag($path, $code, qr/(?<![\w.`])(?:java|javax|android)\s*\.\s*[\w*]+/, "KMP-01: platform package in a common source set")
        if $path =~ m{/src/(.*)}s && $1 =~ m{^common[^/]*/};
    # UI-05: left and right, absolute variants, in the app's Kotlin files (not build-logic or architecture-tests).
    flag($path, $code, $LEFT_RIGHT, "UI-05: left or right layout API")
        if $path =~ /\.kt$/ && $path !~ m{^(?:build-logic|architecture-tests)/src/};
    # TEST-01: no mocking library.
    flag($path, $code, qr/(?<![\w.])(?:io\s*\.\s*mockk|org\s*\.\s*mockito|dev\s*\.\s*mokkery|io\s*\.\s*mockative|org\s*\.\s*easymock|org\s*\.\s*powermock|com\s*\.\s*nhaarman)\b/, "TEST-01: mocking library");
    # DATA-03: no destructive migration fallback.
    flag($path, $code, qr/\bfallbackToDestructiveMigration\w*/, "DATA-03: destructive migration fallback");
    # BUILD-03: no kapt in a build script (the plugin id is a string, so only the comments are blanked here).
    flag($path, code_of($text, 1), qr/\bkapt\w*\s*\(|\bkotlin-kapt\b|\bkotlin\s*\(\s*"kapt"\s*\)|\borg\.jetbrains\.kotlin\.kapt\b|\bcom\.android\.legacy-kapt\b|\bplugins\.[\w.]*kapt\b/, "BUILD-03: kapt")
        if $path =~ /\.kts$/;
    # KT-08: a bare generic catch clause and a typealias of one everywhere, boundary files included (they catch
    # through `runCatching`, Flow `catch` or a handler); the other catch-alls outside ALLOWED_CATCH_ALL.
    flag($path, $code, qr/\bcatch\s*\(\s*\w+\s*:\s*$GENERIC\s*\)/, "KT-08: generic catch");
    flag($path, $code, qr/\btypealias\s+\w+\s*=\s*$GENERIC\b/, "KT-08: typealias of a generic exception");
    flag($path, $code, qr/^[ \t]*import\s+[\w.]+\s+as\s+\w+/m, "KT-08: import alias that hides a checked name")
        if $code =~ /^[ \t]*import\s+[\w.]*\b(?:runCatching|recoverCatching|mapCatching|catch|CoroutineExceptionHandler|retry|retryWhen|Throwable|Exception|RuntimeException|Error|Suppress)\s+as\s/m;
    next if $catch_all_ok->{$path};
    flag($path, $code, qr/\b(?:runCatching|recoverCatching|mapCatching)\b/, "KT-08: Result catch-all");
    flag($path, $code, qr/\bCoroutineExceptionHandler\s*[{(]|\bobject\s*:\s*(?:[\w.<>]+\s*,\s*)*CoroutineExceptionHandler\b/, "KT-08: CoroutineExceptionHandler");
    flag($path, $code, qr/\bcatch\s*\((?!\s*\w+\s*:)/, "KT-08: Flow catch without a trailing lambda");
}

if ($batch_in) { close($batch_in); close($batch_out) }
if (@bad) {
    print STDERR "$_\n" for @bad;
    print STDERR "check-staged: ", scalar(@bad), " finding(s); see docs/standards.md for each rule.\n";
    exit 1;
}
exit 0;
