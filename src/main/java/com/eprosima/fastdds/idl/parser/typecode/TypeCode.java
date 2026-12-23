// Copyright 2022 Proyectos y Sistemas de Mantenimiento SL (eProsima).
//
// Licensed under the Apache License, Version 2.0 (the "License");
// you may not use this file except in compliance with the License.
// You may obtain a copy of the License at
//
//     http://www.apache.org/licenses/LICENSE-2.0
//
// Unless required by applicable law or agreed to in writing, software
// distributed under the License is distributed on an "AS IS" BASIS,
// WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
// See the License for the specific language governing permissions and
// limitations under the License.

package com.eprosima.fastdds.idl.parser.typecode;

import com.eprosima.idl.parser.exception.RuntimeGenerationException;

public interface TypeCode
{
    static long cdr_alignment(
            long current_alignment,
            long data_size)
    {
        return (data_size - (current_alignment % data_size)) & (data_size - 1);
    }

    /*
     * Returns the maximum serialized size between XCDRv1 and XCDRv2.
     */
    public long maxSerializedSize(
            long current_alignment);

    /*
     * Returns the maximum serialized size for a plain Type
     */
    public long maxPlainTypeSerializedSize(
            long current_alignment,
            long align64) throws RuntimeGenerationException;


    /*
     * The structure this type is, directly or through aliases, or null when it is not one. serialize_key() writes
     * only the key of a member of this structure, as Fast DDS Dynamic Types do.
     */
    static StructTypeCode key_struct(
            com.eprosima.idl.parser.typecode.TypeCode typecode)
    {
        typecode = resolve_alias(typecode);
        return typecode instanceof StructTypeCode ? (StructTypeCode)typecode : null;
    }

    /*
     * The union this type is, directly or through aliases, when its discriminator is a key member, or null otherwise.
     * The KeyHolder type of such a union only has the discriminator, so serialize_key() writes only the discriminator
     * of a member of this union (DDS-XTypes 1.3, 7.2.2.4.7). The KeyHolder type of any other union is the union itself.
     */
    static com.eprosima.idl.parser.typecode.UnionTypeCode key_discriminator_union(
            com.eprosima.idl.parser.typecode.TypeCode typecode)
    {
        typecode = resolve_alias(typecode);
        if (typecode instanceof com.eprosima.idl.parser.typecode.UnionTypeCode)
        {
            com.eprosima.idl.parser.typecode.UnionTypeCode union_type =
                    (com.eprosima.idl.parser.typecode.UnionTypeCode)typecode;
            if (null != union_type.getDiscriminator() && union_type.getDiscriminator().isAnnotationKey())
            {
                return union_type;
            }
        }
        return null;
    }

    /*
     * Maximum size of what serialize_key() writes for a member of this type, aligned from @p current_alignment.
     */
    static long max_key_member_serialized_size(
            com.eprosima.idl.parser.typecode.TypeCode typecode,
            long current_alignment)
    {
        StructTypeCode struct_type = key_struct(typecode);
        if (null != struct_type)
        {
            return struct_type.maxKeySerializedSize(current_alignment);
        }

        com.eprosima.idl.parser.typecode.UnionTypeCode union_type = key_discriminator_union(typecode);
        if (null != union_type)
        {
            return ((TypeCode)union_type.getDiscriminator().getTypecode()).maxSerializedSize(current_alignment);
        }

        return ((TypeCode)typecode).maxSerializedSize(current_alignment);
    }

    /*
     * Whether the type is a map, directly or through aliases. The KeyHolder type of a structure without key members
     * leaves out its map members, as Fast DDS Dynamic Types do.
     */
    static boolean is_map(
            com.eprosima.idl.parser.typecode.TypeCode typecode)
    {
        return resolve_alias(typecode) instanceof com.eprosima.idl.parser.typecode.MapTypeCode;
    }

    static com.eprosima.idl.parser.typecode.TypeCode resolve_alias(
            com.eprosima.idl.parser.typecode.TypeCode typecode)
    {
        while (typecode instanceof com.eprosima.idl.parser.typecode.AliasTypeCode)
        {
            typecode = ((com.eprosima.idl.parser.typecode.AliasTypeCode)typecode).getTypedefContentTypeCode();
        }
        return typecode;
    }

    default StructTypeCode getKeyStruct()
    {
        return key_struct((com.eprosima.idl.parser.typecode.TypeCode)this);
    }

    default boolean isIsKeyStructType()
    {
        return getKeyStruct() != null;
    }

    default boolean isIsKeyDiscriminatorUnionType()
    {
        return key_discriminator_union((com.eprosima.idl.parser.typecode.TypeCode)this) != null;
    }

}
