/*
 * Android fixed-profile PPD adapter for Samsung SL-M2070 series.
 * The Value implementation below is retained from SpliX; see COPYING.
 */
#include "ppdfile.h"
#include <string.h>
#include <ctype.h>
#include "errlog.h"

static const char *paperName(int id) {
    switch (id) {
        case 1: return "Letter";
        case 2: return "Legal";
        case 3: return "A5";
        case 4: return "B5";
        case 5: return "Oficio";
        default: return "A4";
    }
}

PPDFile::PPDFile() : _isOpen(false), _paperType(0) {}
PPDFile::~PPDFile() { close(); }
bool PPDFile::open(const char *, const char *, const char *) { _isOpen = true; return true; }
void PPDFile::close() { _isOpen = false; }
void PPDFile::setPaperType(int paperType) { _paperType = paperType; }

PPDValue PPDFile::get(const char *name, const char *opt) {
    PPDValue value;
    if (!_isOpen || !name) return value;
    const char *result = NULL;
    if (!opt && !strcmp(name, "BandSize")) return PPDValue("128");
    if (!opt && !strcmp(name, "SpecialBandWidth")) return PPDValue("True");
    if (!opt && !strcmp(name, "FixedBandWidth")) return PPDValue("False");
    if (!opt && !strcmp(name, "PacketSize")) return PPDValue("512");
    if (!opt && !strcmp(name, "QPDLVersion")) return PPDValue("3");
    if (!opt && !strcmp(name, "Manufacturer")) return PPDValue("Samsung");
    if (!opt && !strcmp(name, "ModelName")) return PPDValue("M2070 Series");
    if (!opt && !strcmp(name, "ColorDevice")) return PPDValue("False");
    if (!opt && !strcmp(name, "MediaSize")) return PPDValue(paperName(_paperType));
    if (!opt && !strcmp(name, "PageSize")) return PPDValue(paperName(_paperType));
    if (!opt && !strcmp(name, "InputSlot")) return PPDValue("Auto");
    if (!opt && !strcmp(name, "EconoMode")) return PPDValue("0");
    if (!opt && !strcmp(name, "JamRecovery")) return PPDValue("False");
    if (opt && !strcmp(opt, "QPDL") && !strcmp(name, "QPDLVersion")) return PPDValue("3");
    if (opt && !strcmp(opt, "QPDL") && !strcmp(name, "BandSize")) return PPDValue("128");
    if (opt && !strcmp(opt, "QPDL") && !strcmp(name, "SpecialBandWidth")) return PPDValue("True");
    if (opt && !strcmp(opt, "QPDL") && !strcmp(name, "FixedBandWidth")) return PPDValue("False");
    if (opt && !strcmp(opt, "QPDL") && !strcmp(name, "PacketSize")) return PPDValue("512");
    if (opt && !strcmp(opt, "QPDL") && !strcmp(name, "QPDLVersion")) return PPDValue("3");
    if (opt && !strcmp(opt, "General") && !strcmp(name, "DocHeaderValues")) return PPDValue("<0><0><1>");
    if (opt && !strcmp(opt, "PJL") && !strcmp(name, "BeginPJL")) return PPDValue("<1B>%-12345X");
    if (opt && !strcmp(opt, "PJL") && !strcmp(name, "EndPJL")) return PPDValue("<09><1B>%-12345X");
    return value;
}

PPDValue PPDFile::getPageSize(const char *name) {
    PPDValue value;
    if (!name) return value;
    if (!strcasecmp(name, "A4")) value.set(595.28f, 841.89f, 11.52f, 15.59f);
    else if (!strcasecmp(name, "Letter")) value.set(612.0f, 792.0f, 11.52f, 15.59f);
    else if (!strcasecmp(name, "Legal")) value.set(612.0f, 1008.0f, 11.52f, 15.59f);
    else if (!strcasecmp(name, "A5")) value.set(419.53f, 595.28f, 11.52f, 15.59f);
    else if (!strcasecmp(name, "B5")) value.set(498.90f, 708.66f, 11.52f, 15.59f);
    else if (!strcasecmp(name, "Oficio")) value.set(612.0f, 972.0f, 11.52f, 15.59f);
    return value;
}

/*
 * Gestion des valeurs du PPD
 * PPD values management
 */
PPDFile::Value::Value()
{
    _value = NULL;
    _out = NULL;
    _preformatted = NULL;
    _width = 0.;
    _height = 0.;
    _marginX = 0.;
    _marginY = 0.;
}

PPDFile::Value::Value(const char *value)
{
    _value = value;
    _out = value;
    _preformatted = NULL;
    _width = 0.;
    _height = 0.;
    _marginX = 0.;
    _marginY = 0.;
}

PPDFile::Value::~Value()
{
    if (_preformatted)
        delete[] _preformatted;
}

PPDFile::Value& PPDFile::Value::set(const char *value)
{
    if (_preformatted) {
        delete[] _preformatted;
        _preformatted = NULL;
    }
    _value = value;
    _out = _value;

    return *this;
}

PPDFile::Value& PPDFile::Value::set(float width, float height, float marginX,
    float marginY)
{
    _width = width;
    _height = height;
    _marginX = marginX;
    _marginY = marginY;

    return *this;
}

PPDFile::Value& PPDFile::Value::setPreformatted()
{
    const char *str = _value;
    unsigned int i;

    if (!str)
        return *this;

    _preformatted = new char[strlen(str)];
    for (i=0; *str; str++) {
        if (*str == '<' && strlen(str) >= 3 && isxdigit(*(str+1))) {
            char temp[3] = {0, 0, 0};

            str++;
            temp[0] = *str;
            str++;
            if (*str != '>' && (!isxdigit(*str) || *(str + 1) != '>')) {
                _preformatted[i] = '<';
                _preformatted[i+1] = temp[0];
                i += 2;
                continue;
            }
            if (*str != '>') {
                temp[1] = *str;
                str++;
            }
            _preformatted[i] = (char)strtol((char *)&temp, (char **)NULL,16);
            i++;
            continue;
        }
        _preformatted[i] = *str;
        i++;
    }
    _preformatted[i] = 0;
    _out = _preformatted;

    return *this;
}

char* PPDFile::Value::deepCopy() const
{
    char *tmp;

    if (!_out)
        return NULL;
    tmp = new char[strlen(_out)+1];
    strcpy(tmp, _out);

    return tmp;
}

bool PPDFile::Value::isTrue() const
{
    if (!_out)
        return false;
    if (!strcmp(_out, "1") || !strcasecmp(_out, "true") ||
        !strcasecmp(_out, "enable") || !strcasecmp(_out, "enabled") ||
        !strcasecmp(_out, "yes") || !strcasecmp(_out, "on"))
        return true;
    return false;
}

bool PPDFile::Value::operator == (const char* val) const
{
    if (!_out)
        return false;
    return !strcasecmp(_out, val);
}

bool PPDFile::Value::operator != (const char* val) const
{
    if (!_out)
        return true;
    return strcasecmp(_out, val);
}



/*
 * Opérateur d'assignation
 * Assignment operator
 */
void PPDFile::Value::operator = (const PPDFile::Value &val)
{
    if (_preformatted)
        delete[] _preformatted;
    _value = val._value;
    _out = val._out;
    _preformatted = val._preformatted;
    _width = val._width;
    _height = val._height;
    _marginX = val._marginX;
    _marginY = val._marginY;
}


/* vim: set expandtab tabstop=4 shiftwidth=4 smarttab tw=80 cin enc=utf8: */
