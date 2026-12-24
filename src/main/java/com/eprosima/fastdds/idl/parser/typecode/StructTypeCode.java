// Copyright 2016 Proyectos y Sistemas de Mantenimiento SL (eProsima).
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
import com.eprosima.idl.parser.typecode.AliasTypeCode;
import com.eprosima.idl.parser.typecode.ArrayTypeCode;
import com.eprosima.idl.parser.typecode.MapTypeCode;
import com.eprosima.idl.parser.typecode.Member;
import com.eprosima.idl.parser.typecode.SequenceTypeCode;
import com.eprosima.idl.parser.typecode.UnionTypeCode;
import com.eprosima.idl.parser.tree.Annotation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

public class StructTypeCode extends com.eprosima.idl.parser.typecode.StructTypeCode
    implements MemberedTypeCode
{
    public StructTypeCode(
            String scope,
            String name)
    {
        super(scope, name);
    }

    public boolean isHasKey()
    {
        boolean returnedValue = false;

        if (getEnclosedInheritance() != null)
        {
            returnedValue |= ((StructTypeCode)getEnclosedInheritance()).isHasKey();
        }

        for (int count = 0; count < getMembers().size() && !returnedValue; ++count)
        {
            Member member = getMembers().get(count);
            returnedValue = member.isAnnotationKey();
        }

        return returnedValue;
    }

    public String getMaxSerializedSize()
    {
        return Long.toString(maxSerializedSize(0));
    }

    @Override
    public long maxSerializedSize(
            long current_alignment)
    {
        long initial_alignment = current_alignment;
        com.eprosima.idl.parser.typecode.TypeCode.ExtensibilityKind struct_ext_kind = get_extensibility();

        if (!detect_recursive_)
        {
            detect_recursive_ = true;
            current_alignment = MemberedTypeCode.xcdr_extra_header_serialized_size(current_alignment, struct_ext_kind);

            for (Member member : getAllMembers())
            {
                if (member.isAnnotationNonSerialized())
                {
                    continue;
                }
                current_alignment = MemberedTypeCode.xcdr_extra_member_serialized_size(
                        current_alignment,
                        struct_ext_kind, member.isAnnotationOptional(),
                        member);
                current_alignment += ((TypeCode)member.getTypecode()).maxSerializedSize(current_alignment);
            }

            current_alignment = MemberedTypeCode.xcdr_extra_endheader_serialized_size(current_alignment, struct_ext_kind);
            detect_recursive_ = false;
        }

        return current_alignment - initial_alignment;
    }

    /*!
     * @brief Members written by the generated serialize_key(), in MemberId order, inherited ones included: the key
     * members, or all the members except maps if the structure has no key members (DDS-XTypes 1.3, 7.6.8: KeyHolder
     * type). Members are sorted by MemberId across the whole hierarchy, as in Fast DDS Dynamic Types, so a base member
     * with a higher @id goes after a derived one. Maps are left out as in Fast DDS Dynamic Types, because they cannot be
     * part of a key (DDS-XTypes 1.3, 7.2.2.4.4.4.8). @non_serialized members are never serialized.
     */
    public List<Member> getKeyHolderMembers()
    {
        List<Member> key_members = new ArrayList<Member>();
        boolean has_key = isHasKey();

        for (Member member : getAllMembers())
        {
            if (!member.isAnnotationNonSerialized() &&
                    (has_key ? member.isAnnotationKey() : !TypeCode.is_map(member.getTypecode())))
            {
                key_members.add(member);
            }
        }

        Collections.sort(key_members, (m1, m2) -> Integer.compare(m1.get_id(), m2.get_id()));
        return key_members;
    }

    /*!
     * @brief Maximum size of what the generated serialize_key() writes, aligned from @p current_alignment.
     * The KeyHolder type is FINAL, so no XCDR header is counted. A member whose type is a structure, directly or
     * through aliases (the same check as serialize_key() in TypesCdrAuxHeaderImpl.stg), only contributes its own key,
     * and a member whose type is a union with a key discriminator only contributes its discriminator.
     */
    public long maxKeySerializedSize(
            long current_alignment)
    {
        long initial_alignment = current_alignment;

        if (!detect_recursive_)
        {
            detect_recursive_ = true;

            for (Member member : getKeyHolderMembers())
            {
                current_alignment += TypeCode.max_key_member_serialized_size(member.getTypecode(), current_alignment);
            }

            detect_recursive_ = false;
        }

        return current_alignment - initial_alignment;
    }

    public String getMaxKeySerializedSize()
    {
        return Long.toString(maxKeySerializedSize(0));
    }

    /*!
     * @brief Whether the key written by the generated serialize_key() has no maximum size, because it contains an
     * unbounded sequence or map.
     * The maximum key size counts these with the elements set by -default-container-prealloc-size (none by default),
     * so it cannot decide the key hash: such a key always uses MD5, as in Fast DDS Dynamic Types. Unbounded strings
     * are not checked: they are counted as 255 characters, which is already above the 16 bytes of a raw key hash.
     */
    public boolean isKeyUnbounded()
    {
        return isKeyUnbounded(newTypeCodeSet(), newTypeCodeSet());
    }

    private static Set<com.eprosima.idl.parser.typecode.TypeCode> newTypeCodeSet()
    {
        return Collections.newSetFromMap(new IdentityHashMap<com.eprosima.idl.parser.typecode.TypeCode, Boolean>());
    }

    /*!
     * @param key_visited Structures whose key has already been checked.
     * @param full_visited Types whose complete serialization has already been checked.
     */
    private boolean isKeyUnbounded(
            Set<com.eprosima.idl.parser.typecode.TypeCode> key_visited,
            Set<com.eprosima.idl.parser.typecode.TypeCode> full_visited)
    {
        if (!key_visited.add(this))
        {
            return false;
        }

        for (Member member : getKeyHolderMembers())
        {
            // The discriminator of a union cannot be a collection.
            if (null != TypeCode.key_discriminator_union(member.getTypecode()))
            {
                continue;
            }

            StructTypeCode key_struct = TypeCode.key_struct(member.getTypecode());
            if (key_struct != null ?
                    key_struct.isKeyUnbounded(key_visited, full_visited) :
                    hasUnboundedCollection(member.getTypecode(), full_visited))
            {
                return true;
            }
        }

        return false;
    }

    /*!
     * @brief Whether serialize_key() writes a non-optional @external member, here or in the key of a member structure.
     * Such a member is null in a default constructed value, and serializing it throws.
     */
    public boolean isKeyHasExternal()
    {
        return keyHasExternal(newTypeCodeSet());
    }

    private boolean keyHasExternal(
            Set<com.eprosima.idl.parser.typecode.TypeCode> visited)
    {
        if (!visited.add(this))
        {
            return false;
        }

        for (Member member : getKeyHolderMembers())
        {
            if (member.isAnnotationExternal() && !member.isAnnotationOptional())
            {
                return true;
            }

            StructTypeCode key_struct = TypeCode.key_struct(member.getTypecode());
            if (key_struct != null && key_struct.keyHasExternal(visited))
            {
                return true;
            }
        }

        return false;
    }

    /*!
     * @brief Whether a @non_serialized member is reachable from this structure, at any depth. Fast DDS Dynamic Types
     * have no such members, so they read the serialized values of these types differently.
     */
    public boolean isHasNonSerializedContent()
    {
        return hasNonSerializedContent(this, newTypeCodeSet());
    }

    private static boolean hasNonSerializedContent(
            com.eprosima.idl.parser.typecode.TypeCode type,
            Set<com.eprosima.idl.parser.typecode.TypeCode> visited)
    {
        type = TypeCode.resolve_alias(type);

        if (null == type || !visited.add(type))
        {
            return false;
        }

        if (type instanceof SequenceTypeCode)
        {
            return hasNonSerializedContent(((SequenceTypeCode)type).getContentTypeCode(), visited);
        }
        else if (type instanceof MapTypeCode)
        {
            return hasNonSerializedContent(((MapTypeCode)type).getKeyTypeCode(), visited) ||
                   hasNonSerializedContent(((MapTypeCode)type).getValueTypeCode(), visited);
        }
        else if (type instanceof ArrayTypeCode)
        {
            return hasNonSerializedContent(((ArrayTypeCode)type).getContentTypeCode(), visited);
        }
        else if (type instanceof com.eprosima.idl.parser.typecode.StructTypeCode ||
                type instanceof UnionTypeCode)
        {
            List<Member> members = type instanceof com.eprosima.idl.parser.typecode.StructTypeCode ?
                    ((com.eprosima.idl.parser.typecode.StructTypeCode)type).getAllMembers() :
                    ((UnionTypeCode)type).getMembers();
            for (Member member : members)
            {
                if (member.isAnnotationNonSerialized() || hasNonSerializedContent(member.getTypecode(), visited))
                {
                    return true;
                }
            }
        }

        return false;
    }

    /*!
     * @brief Whether values of @p type, serialized completely, can hold an unbounded sequence or map.
     */
    private static boolean hasUnboundedCollection(
            com.eprosima.idl.parser.typecode.TypeCode type,
            Set<com.eprosima.idl.parser.typecode.TypeCode> visited)
    {
        while (type instanceof AliasTypeCode)
        {
            type = ((AliasTypeCode)type).getTypedefContentTypeCode();
        }

        if (null == type || !visited.add(type))
        {
            return false;
        }

        if (type instanceof SequenceTypeCode)
        {
            SequenceTypeCode sequence = (SequenceTypeCode)type;
            return sequence.isUnbound() || hasUnboundedCollection(sequence.getContentTypeCode(), visited);
        }
        else if (type instanceof MapTypeCode)
        {
            MapTypeCode map = (MapTypeCode)type;
            return map.isUnbound() || hasUnboundedCollection(map.getKeyTypeCode(), visited) ||
                   hasUnboundedCollection(map.getValueTypeCode(), visited);
        }
        else if (type instanceof ArrayTypeCode)
        {
            return hasUnboundedCollection(((ArrayTypeCode)type).getContentTypeCode(), visited);
        }
        else if (type instanceof com.eprosima.idl.parser.typecode.StructTypeCode ||
                type instanceof UnionTypeCode)
        {
            List<Member> members = type instanceof com.eprosima.idl.parser.typecode.StructTypeCode ?
                    ((com.eprosima.idl.parser.typecode.StructTypeCode)type).getAllMembers() :
                    ((UnionTypeCode)type).getMembers();
            for (Member member : members)
            {
                if (!member.isAnnotationNonSerialized() && hasUnboundedCollection(member.getTypecode(), visited))
                {
                    return true;
                }
            }
        }

        return false;
    }

    public String getMaxXCDRv1PlainTypeSerializedSize() throws RuntimeGenerationException
    {
        return Long.toString(maxPlainTypeSerializedSize(0, 8));
    }

    public String getMaxXCDRv2PlainTypeSerializedSize() throws RuntimeGenerationException
    {
        return Long.toString(maxPlainTypeSerializedSize(0, 4));
    }

    @Override
    public long maxPlainTypeSerializedSize(
            long current_alignment,
            long align64) throws RuntimeGenerationException
    {
        if (ExtensibilityKind.FINAL != get_extensibility())
        {
            throw new RuntimeGenerationException("StructTypeCode::maxPlainTypeSerializedSize(): only FINAL structures can be plain.");
        }

        long initial_alignment = current_alignment;

        if (getEnclosedInheritance() != null)
        {
            current_alignment += ((StructTypeCode)getEnclosedInheritance()).maxPlainTypeSerializedSize(current_alignment, align64);
        }

        for (Member member : getMembers())
        {
            if (member.isAnnotationNonSerialized())
            {
                continue;
            }

            if (member.isIsPlain())
            {
                current_alignment += ((TypeCode)member.getTypecode()).maxPlainTypeSerializedSize(current_alignment, align64);
            }
            else
            {
                throw new RuntimeGenerationException("StructTypeCode::maxPlainTypeSerializedSize(): A member returned being non-plain.");
            }
        }

        return current_alignment - initial_alignment;
    }

    public void setIsTopic(
            boolean value)
    {
        istopic_ = value;
    }

    public boolean isIsTopic()
    {
        return istopic_;
    }

    public ArrayList<String> getNamespaces()
    {
        ArrayList<String> namespaces = new ArrayList<String>();
        String scopes = getScope();
        int ch_pos = scopes.indexOf("::");

        while (0 < ch_pos)
        {
            namespaces.add(scopes.substring(0, ch_pos));
            scopes = scopes.substring(ch_pos + 2);
            ch_pos = scopes.indexOf("::");
        }

        if (!scopes.isEmpty())
        {
            namespaces.add(scopes);
        }

        return namespaces;
    }

    private boolean istopic_ = true;
}
