/*
 * ─────────────────────────────────────────────
 * Licensed under the MIT License.
 *
 * Zio is not affiliated with or endorsed by Mio.
 * Provided "as is", without warranty of any kind.
 * ─────────────────────────────────────────────
 */

package dev.schizo.client.settings;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;

public abstract class SetSetting<E> extends Setting<Set<E>> {
   private E lastChangedEntry;

   public Set<String> getFormattedValues() {
      ObjectOpenHashSet<String> formattedValues = new ObjectOpenHashSet<>();
      Set<E> values = this.getValue();
      for (E entry : values) {
         String formattedEntry = this.formatEntry(entry);
         formattedValues.add(formattedEntry);
      }
      return formattedValues;
   }

   @SafeVarargs
   public SetSetting(String name, E... defaultEntries) {
      super(name, new ObjectOpenHashSet<>());
      this.initializeEntries(defaultEntries);
   }

   @SafeVarargs
   public SetSetting(String name, Predicate<? super Set<E>> visibility, E... defaultEntries) {
      super(name, new ObjectOpenHashSet<>(), visibility);
      this.initializeEntries(defaultEntries);
   }

   private void initializeEntries(E... defaultEntries) {
      ObjectOpenHashSet<E> initialValues = new ObjectOpenHashSet<>();
      this.setValue(initialValues);
      this.getDefaultValue().addAll(List.of(defaultEntries));
      this.getValue().addAll(List.of(defaultEntries));
   }

   @Override
   public void reset() {
      this.setValue(new ObjectOpenHashSet<>(this.getDefaultValue()));
   }

   public abstract E parseEntry(String text);

   public void removeEntry(E entry) {
      if (entry != null) {
         this.mutateEntry(entry, false);
      }
   }

   public abstract Collection<E> getAvailableEntries();

   @Override
   public JsonElement toJson() {
      JsonArray json = new JsonArray();
      Set<E> values = this.getValue();
      for (E entry : values) {
         String formattedEntry = this.formatEntry(entry);
         json.add(formattedEntry);
      }
      return json;
   }

   public boolean containsEntry(Object entry) {
      if (entry == null) {
         return false;
      }
      Set<E> values = this.getValue();
      return values.contains(entry);
   }

   public void removeParsedEntry(String text) {
      if (text != null) {
         E entry = this.parseEntry(text);
         this.removeEntry(entry);
      }
   }

   public boolean containsParsedEntry(String text) {
      if (text == null) {
         return false;
      }
      E entry = this.parseEntry(text);
      return this.containsEntry(entry);
   }

   public abstract String formatEntry(E entry);

   @Override
   public void parseValue(String text) {
      E entry = this.parseEntry(text);
      if (entry == null) {
         throw new IllegalArgumentException();
      }
      if (this.containsEntry(entry)) {
         this.removeEntry(entry);
      } else {
         this.addEntry(entry);
      }
   }

   public void addEntry(E entry) {
      if (entry != null) {
         this.mutateEntry(entry, true);
      }
   }

   protected final void mutateEntries(Consumer<Set<E>> mutation) {
      Set<E> updated = new ObjectOpenHashSet<>(this.getValue());
      mutation.accept(updated);
      this.setValue(updated);
   }

   private void mutateEntry(E entry, boolean add) {
      E previousChangedEntry = this.lastChangedEntry;
      try {
         Set<E> updated = new ObjectOpenHashSet<>(this.getValue());
         if (add) {
            updated.add(entry);
         } else {
            updated.remove(entry);
         }
         this.lastChangedEntry = entry;
         this.setValue(updated);
      } catch (RuntimeException | Error failure) {
         this.lastChangedEntry = previousChangedEntry;
         throw failure;
      }
   }

   public Collection<String> getFormattedAvailableEntries() {
      HashSet<String> formattedEntries = new HashSet<>();
      Collection<E> availableEntries = this.getAvailableEntries();
      for (E entry : availableEntries) {
         String formattedEntry = this.formatEntry(entry);
         formattedEntries.add(formattedEntry);
      }
      return formattedEntries;
   }

   public void addParsedEntry(String text) {
      if (text != null) {
         E entry = this.parseEntry(text);
         this.addEntry(entry);
      }
   }

   public E getLastChangedEntry() {
      return this.lastChangedEntry;
   }
}
